import { create } from 'zustand'
import { createJSONStorage, persist } from 'zustand/middleware'
import type { User } from '../types'

interface AuthState {
  user: User | null
  /** Short-lived JWT sent as "Authorization: Bearer …" on every API call. */
  accessToken: string | null
  /** Long-lived token that gets a new access token from POST /api/auth/refresh. */
  refreshToken: string | null
  setSession: (user: User, accessToken: string, refreshToken: string) => void
  setTokens: (accessToken: string, refreshToken: string) => void
  logout: () => void
}

export const useAuth = create<AuthState>()(
  persist(
    (set) => ({
      user: null,
      accessToken: null,
      refreshToken: null,
      setSession: (user, accessToken, refreshToken) => set({ user, accessToken, refreshToken }),
      setTokens: (accessToken, refreshToken) => set({ accessToken, refreshToken }),
      logout: () => set({ user: null, accessToken: null, refreshToken: null }),
    }),
    { name: 'healthtrail-auth', storage: createJSONStorage(() => localStorage) },
  ),
)

/** The logged-in user inside a role-protected route. */
export function useCurrentUser(): User {
  const user = useAuth((s) => s.user)
  if (!user) throw new Error('useCurrentUser used outside a protected route')
  return user
}
