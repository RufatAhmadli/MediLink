import { newId } from '../lib/clinical'
import { db, mutate } from '../store/db'
import { useAuth } from '../store/auth'
import type { Patient, Role, User } from '../types'
import { api, withFallback } from './api'
import { delay } from './shared'

// Accounts live in identity-service. Logging in returns a JWT that the other services check.
// Each function tries identity-service first and, when the backend is not running, uses the
// in-browser demo data as before (any password works there).

/** As identity-service sends a user. */
interface UserDto {
  id: string
  email: string
  role: Role
  displayName: string
  personId: string
  organizationId: string | null
}

interface TokenResponse {
  accessToken: string
  refreshToken: string
  user: UserDto
}

/** The frontend's User keeps one id: the patient, the doctor, or for lab staff their lab. */
const toUser = (u: UserDto): User => ({
  id: u.id,
  role: u.role,
  email: u.email,
  displayName: u.displayName,
  refId: u.role === 'lab' ? (u.organizationId ?? u.personId) : u.personId,
})

/**
 * Saves the tokens, then makes sure the patient also exists in the in-browser demo data,
 * which the screens not yet connected to the backend still read.
 */
async function startSession(tokens: TokenResponse): Promise<User> {
  const user = toUser(tokens.user)
  useAuth.getState().setSession(user, tokens.accessToken, tokens.refreshToken)
  if (user.role === 'patient' && !db().patients.some((p) => p.id === user.refId)) {
    const me = await api<{ patient: Patient | null }>('/api/me')
    const patient = me.patient
    if (patient) mutate((d) => ({ patients: [...d.patients, patient], users: [...d.users, user] }))
  }
  return user
}

/** A demo-data session has no tokens: only the screens that read the demo data work with it. */
function startMockSession(user: User): User {
  useAuth.getState().setSession(user, '', '')
  return user
}

const mockAccounts = () => db().users.filter((u) => u.id.startsWith('u-'))

/** Demo accounts the in-browser data also knows, so every screen has something to show. */
export function getDemoAccounts(): Promise<User[]> {
  return withFallback(
    async () => {
      const accounts = await api<UserDto[]>('/api/auth/demo-accounts', { anonymous: true })
      const known = new Set(db().users.map((u) => u.id))
      return accounts.filter((a) => known.has(a.id)).map(toUser)
    },
    async () => mockAccounts(),
  )
}

export function demoLogIn(userId: string): Promise<User> {
  return withFallback(
    async () => startSession(await api<TokenResponse>('/api/auth/demo-login', { method: 'POST', body: { userId }, anonymous: true })),
    async () => {
      await delay(300)
      const user = mockAccounts().find((u) => u.id === userId)
      if (!user) throw new Error('Unknown demo account')
      return startMockSession(user)
    },
  )
}

/** With the demo data, any password works: the email picks an account, otherwise the role's first one. */
export function logIn(role: Role, email: string, password: string): Promise<User> {
  return withFallback(
    async () => startSession(await api<TokenResponse>('/api/auth/login', { method: 'POST', body: { email: email.trim(), password }, anonymous: true })),
    async () => {
      await delay(300)
      const users = db().users.filter((u) => u.role === role)
      const match = users.find((u) => u.email.toLowerCase() === email.trim().toLowerCase())
      return startMockSession(match ?? users[0])
    },
  )
}

/** Ends the session here and tells identity-service to cancel the refresh token. */
export async function logOut(): Promise<void> {
  const { refreshToken, logout } = useAuth.getState()
  logout()
  if (refreshToken) await api('/api/auth/logout', { method: 'POST', body: { refreshToken }, anonymous: true }).catch(() => {})
}

export interface SignUpDraft {
  name: string
  birthDate: string
  phone: string
  email: string
  sex: 'male' | 'female'
}

// The password waits here between the form and the SMS step instead of in the page history.
let pendingPassword = ''

/** Pretends to send an SMS code; identity-service has no SMS yet. */
export async function requestSmsCode(phone: string, password: string): Promise<{ sentTo: string }> {
  pendingPassword = password
  await delay(400)
  return { sentTo: phone }
}

/** Any 6 digits are accepted. Creates the patient's account (in identity-service, or in the demo data) and signs them in. */
export async function verifySmsCode(draft: SignUpDraft, code: string): Promise<User> {
  if (!/^\d{6}$/.test(code)) throw new Error('Enter the 6-digit code')
  const user = await withFallback(
    async () => {
      if (!pendingPassword) throw new Error('Please fill in the form again')
      const tokens = await api<TokenResponse>('/api/auth/signup', {
        method: 'POST',
        anonymous: true,
        body: { ...draft, phone: draft.phone.trim(), password: pendingPassword, area: 'Baku' },
      })
      return startSession(tokens)
    },
    async () => startMockSession(mockSignUp(draft)),
  )
  pendingPassword = ''
  return user
}

function mockSignUp(draft: SignUpDraft): User {
  const patientId = newId('pt')
  const digits = () => Math.floor(1000 + Math.random() * 9000)
  const user: User = { id: newId('u'), role: 'patient', email: draft.email, displayName: draft.name, refId: patientId }
  mutate((d) => ({
    patients: [
      ...d.patients,
      {
        id: patientId,
        name: draft.name,
        birthDate: draft.birthDate,
        sex: draft.sex,
        phone: draft.phone,
        email: draft.email,
        identifier: `MDL-${digits()}-${digits()}`,
        area: 'Baku',
      },
    ],
    users: [...d.users, user],
  }))
  return user
}
