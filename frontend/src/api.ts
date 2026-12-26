import { QueryClient } from '@tanstack/react-query'
import { authHeader, restore } from './session'

export const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } })

/** JSON request with the access token; refreshes once if it has expired. */
export async function api<T>(path: string, method = 'GET', body?: unknown): Promise<T> {
  const send = () => fetch(`/api/v1${path}`, { method, headers: { ...authHeader(), ...(body ? { 'Content-Type': 'application/json' } : {}) }, body: body ? JSON.stringify(body) : undefined })
  let res = await send()
  if (res.status === 401) { await restore(); res = await send() }
  if (!res.ok) throw new Error((await res.json().catch(() => null))?.message ?? 'The request failed. Try again.')
  return res.status === 204 ? (undefined as T) : res.json()
}
