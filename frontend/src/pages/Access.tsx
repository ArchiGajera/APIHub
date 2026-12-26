import { useState } from 'react'
import { useMutation, useQuery } from '@tanstack/react-query'
import { api, queryClient } from '../api'
import Invoices from './Invoices'
import DataTable from '../components/DataTable'
import { Button, ErrorState, Loading, PageHeader } from '../components/ui'

type Sub = { id: string; status: string; api: string; plan: string; organization: string }
type Key = { id: string; prefix: string; api: string; revoked: boolean; expiresAt?: string | null; lastUsedAt?: string | null }

export default function Access() {
  const subs = useQuery({ queryKey: ['access', 'subs'], queryFn: () => api<Sub[]>('/subscriptions') })
  const keys = useQuery({ queryKey: ['access', 'keys'], queryFn: () => api<Key[]>('/api-keys') })
  const [newKey, setNewKey] = useState('')  // component state only: gone on leaving the page
  const [expiryDate, setExpiryDate] = useState('')
  const done = () => queryClient.invalidateQueries({ queryKey: ['access'] })
  const create = useMutation({
    mutationFn: (subscriptionId: string) => api<{ key: string }>('/api-keys', 'POST', {
      subscriptionId,
      ...(expiryDate ? { expiresAt: `${expiryDate}T23:59:59Z` } : {}),
    }),
    onSuccess: d => { setNewKey(d.key); setExpiryDate(''); return done() },
  })
  const act = useMutation({ mutationFn: (path: string) => api(path, 'POST'), onSuccess: done })
  const bad = subs.isError ? subs : keys.isError ? keys : null
  if (bad) return <div className="p-4"><ErrorState message={bad.error.message} onRetry={() => bad.refetch()} /></div>
  if (!subs.data || !keys.data) return <Loading />
  const now = Date.now()
  return <div className="p-4 sm:p-8">
    <PageHeader title="Subscriptions and API keys" />
    {(create.error || act.error) && <p role="alert" className="text-red-700">{(create.error ?? act.error)!.message}</p>}
    {newKey && <div role="status" className="my-4 rounded-lg border border-amber-300 bg-amber-50 p-4">
      <p>Copy this key now. It won’t be shown again.</p><code className="block break-all py-2">{newKey}</code><Button onClick={() => setNewKey('')}>I’ve saved it</Button></div>}
    <label className="mt-4 block max-w-xs text-sm">Optional key expiry date (applies when creating a key)
      <input type="date" aria-label="Optional key expiry date" value={expiryDate} onChange={e => setExpiryDate(e.target.value)}
        className="mt-1 min-h-11 w-full rounded-md border border-slate-300 bg-white px-3" />
    </label>
    <h2 className="mt-4 text-xl font-semibold">Subscriptions</h2>
    <DataTable rows={subs.data} rowKey={s => s.id} empty="No subscriptions yet. Pick an API in the marketplace." columns={[
      { header: 'API', cell: s => s.api }, { header: 'Plan', cell: s => s.plan }, { header: 'Organization', cell: s => s.organization },
      { header: 'Actions', cell: s => s.status !== 'ACTIVE' ? 'Cancelled' : <span className="flex flex-wrap gap-2">
        <Button disabled={create.isPending} onClick={() => create.mutate(s.id)}>Create key</Button>
        <button className="min-h-11 underline" onClick={() => act.mutate(`/subscriptions/${s.id}/cancel`)}>Cancel plan</button></span> }]} />
    <h2 className="mt-8 text-xl font-semibold">Keys</h2>
    <DataTable rows={keys.data} rowKey={k => k.id} empty="No keys yet." columns={[
      { header: 'API', cell: k => k.api }, { header: 'Key', cell: k => <code>{k.prefix}…</code> },
      { header: 'Expires', cell: k => k.expiresAt ? new Date(k.expiresAt).toLocaleDateString() : 'Never' },
      { header: 'Last used', cell: k => k.lastUsedAt ? new Date(k.lastUsedAt).toLocaleString() : 'Never' },
      { header: 'Status', cell: k => k.revoked ? 'Revoked'
        : k.expiresAt && new Date(k.expiresAt).getTime() <= now ? 'Expired'
        : <button className="min-h-11 underline" onClick={() => act.mutate(`/api-keys/${k.id}/revoke`)}>Revoke</button> }]} />
    <Invoices />
  </div>
}
