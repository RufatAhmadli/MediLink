import { useAuth } from '../store/auth'

// Every call to the backend goes through here. Paths start with /api and go to the gateway:
// in development Vite forwards them to localhost:8080 (vite.config.ts), on Vercel vercel.json does.

export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.status = status
  }
}

/** The backend did not answer at all: not started, or no gateway behind this site yet. */
export class BackendUnavailableError extends Error {}

let warned = false

/**
 * Tries the backend first and, only when it cannot be reached, the in-browser demo data instead.
 * Real answers such as a wrong password are still errors, so they are never hidden.
 */
export async function withFallback<T>(real: () => Promise<T>, mock: () => Promise<T>): Promise<T> {
  try {
    return await real()
  } catch (err) {
    if (!(err instanceof BackendUnavailableError)) throw err
    if (!warned) {
      warned = true
      console.info('[HealthTrail] Backend not reachable, using the in-browser demo data.')
    }
    return mock()
  }
}

/**
 * For screens that need a signed-in user: a session from the backend uses it (falling back if it goes away),
 * a demo-data session, which has no token, stays on the demo data.
 */
export function withBackend<T>(real: () => Promise<T>, mock: () => Promise<T>): Promise<T> {
  return useAuth.getState().accessToken ? withFallback(real, mock) : mock()
}

interface Options {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  body?: unknown
  /** Leave off the Authorization header, for login, sign up and refresh. */
  anonymous?: boolean
}

export async function api<T>(path: string, options: Options = {}): Promise<T> {
  let res = await sendOrUnavailable(path, options)
  // The access token lives a short time. On 401, swap the refresh token for a new pair and try once more.
  if (res.status === 401 && !options.anonymous && (await refreshTokens())) {
    res = await sendOrUnavailable(path, options)
  }
  if (!res.ok) throw new ApiError(res.status, await errorMessage(res))
  return (res.status === 204 ? undefined : await res.json()) as T
}

/**
 * No answer, a proxy error (Vite answers 500 when the gateway is down), a gateway that cannot reach the
 * service (502, 503, 504), or an HTML page instead of JSON (a site with no /api forwarding) all mean the
 * backend is not there.
 */
async function sendOrUnavailable(path: string, options: Options): Promise<Response> {
  let res: Response
  try {
    res = await send(path, options)
  } catch {
    throw new BackendUnavailableError('The backend is not reachable')
  }
  const html = (res.headers.get('Content-Type') ?? '').includes('text/html')
  if (html || (res.status >= 500 && !(res.headers.get('Content-Type') ?? '').includes('json'))) {
    throw new BackendUnavailableError('The backend is not reachable')
  }
  if ([502, 503, 504].includes(res.status)) throw new BackendUnavailableError('The backend is not reachable')
  return res
}

function send(path: string, { method = 'GET', body, anonymous }: Options): Promise<Response> {
  const headers: Record<string, string> = { Accept: 'application/json' }
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  const token = useAuth.getState().accessToken
  if (token && !anonymous) headers.Authorization = `Bearer ${token}`
  return fetch(path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) })
}

let refreshing: Promise<boolean> | null = null

/** One refresh at a time: several calls failing together share it. */
function refreshTokens(): Promise<boolean> {
  refreshing ??= (async () => {
    const refreshToken = useAuth.getState().refreshToken
    if (!refreshToken) return false
    const res = await send('/api/auth/refresh', { method: 'POST', body: { refreshToken }, anonymous: true })
    if (!res.ok) {
      useAuth.getState().logout()
      return false
    }
    const tokens = (await res.json()) as { accessToken: string; refreshToken: string }
    useAuth.getState().setTokens(tokens.accessToken, tokens.refreshToken)
    return true
  })().finally(() => {
    refreshing = null
  })
  return refreshing
}

/** The backend answers errors as Problem Details: { title, status, detail }. */
async function errorMessage(res: Response): Promise<string> {
  try {
    const problem = (await res.json()) as { detail?: string; title?: string }
    return problem.detail || problem.title || `Request failed (${res.status})`
  } catch {
    return res.status >= 500 ? 'The server is not reachable right now' : `Request failed (${res.status})`
  }
}
