import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useQuery } from '../../lib/useQuery'
import { demoLogIn, getDemoAccounts } from '../../services/auth'
import { toast } from '../../store/toast'
import type { User } from '../../types'

/** Logs in with a demo account and opens a screen — used by "Try it" buttons. */
export function useDemoLogin() {
  const [busy, setBusy] = useState<string | null>(null)
  const navigate = useNavigate()
  const { data: accounts } = useQuery(getDemoAccounts, [])

  const loginAs = async (account: User, path: string, key = account.id) => {
    setBusy(key)
    try {
      const user = await demoLogIn(account.id)
      toast(`Welcome, ${user.displayName}`)
      navigate(path, { replace: true })
    } catch (err) {
      toast((err as Error).message)
      setBusy(null)
    }
  }

  const tryFeature = (userId: string, path: string) => {
    const user = accounts?.find((a) => a.id === userId)
    if (user) loginAs(user, path, `${userId}${path}`)
  }

  return { accounts, busy, setBusy, loginAs, tryFeature }
}
