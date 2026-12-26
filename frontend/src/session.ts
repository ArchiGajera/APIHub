import { useSyncExternalStore } from 'react'

export type User = { id: string; name: string; email: string; role: 'CONSUMER' | 'PROVIDER' | 'ADMIN' }
type State = { loading: boolean; user: User | null }
let state: State = { loading: true, user: null }
let accessToken = ''   // memory only, never in browser storage
let restoring: Promise<void> | null = null
const listeners = new Set<() => void>()

export function setSession(data: { accessToken: string; user: User } | null) {
  accessToken = data?.accessToken ?? ''
  state = { loading: false, user: data?.user ?? null }
  listeners.forEach(l => l())
}
export function updateUser(user: User) {
  state = { ...state, user }
  listeners.forEach(l => l())
}
export const useSession = () => useSyncExternalStore(l => { listeners.add(l); return () => listeners.delete(l) }, () => state)
export const authHeader = (): Record<string, string> => accessToken ? { Authorization: `Bearer ${accessToken}` } : {}
export const home = (role: User['role']) => `/${role.toLowerCase()}`

/** Single flight: refresh tokens rotate, and reusing one revokes every session. */
export function restore() {
  const run = async () => {
    try {
      const res = await fetch('/api/v1/auth/refresh', { method: 'POST' })
      setSession(res.ok ? await res.json() : null)
    } catch { setSession(null) }
  }
  // the lock stops two tabs rotating the same cookie at once
  return restoring ??= Promise.resolve(navigator.locks ? navigator.locks.request('apihub-refresh', run) : run()).finally(() => { restoring = null })
}
export async function logout() {
  const res = await fetch('/api/v1/auth/logout', { method: 'POST' })
  if (!res.ok) throw new Error('Logout failed')
  setSession(null)
}
