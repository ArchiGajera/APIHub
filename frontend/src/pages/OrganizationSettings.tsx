import { useState, type FormEvent } from 'react'
import { useMutation, useQuery } from '@tanstack/react-query'
import { api, queryClient } from '../api'
import Profile from './Profile'
import DataTable from '../components/DataTable'
import { Button, ErrorState, Loading, PageHeader } from '../components/ui'

type Summary = { id: string; name: string; role: 'OWNER' | 'MEMBER' }
type Detail = Summary & { members: { id: string; name: string; email: string; role: string }[] }

function OneField({ label, button, type = 'text', save }: { label: string; button: string; type?: string; save: (value: string) => Promise<unknown> }) {
  const [value, setValue] = useState('')
  const m = useMutation({ mutationFn: save, onSuccess: () => { setValue(''); return queryClient.invalidateQueries({ queryKey: ['orgs'] }) } })
  const submit = (e: FormEvent) => { e.preventDefault(); m.mutate(value.trim()) }
  return <form onSubmit={submit} className="my-4">
    <label className="block">{label}
      <span className="mt-1 flex flex-col gap-2 sm:flex-row">
        <input required type={type} maxLength={type === 'email' ? 254 : 120} value={value} onChange={e => setValue(e.target.value)} className="min-h-11 min-w-0 flex-1 rounded-md border border-slate-300 bg-white px-3" />
        <Button type="submit" disabled={m.isPending || !value.trim()}>{button}</Button>
      </span>
    </label>
    {m.isError && <p role="alert" className="text-red-700">{m.error.message}</p>}
    {m.isSuccess && <p role="status" className="text-green-800">Saved.</p>}
  </form>
}

function Organization({ id }: { id: string }) {
  const q = useQuery({ queryKey: ['orgs', id], queryFn: () => api<Detail>(`/organizations/${id}`) })
  if (q.isPending) return <Loading />
  if (q.isError) return <ErrorState message={q.error.message} onRetry={() => q.refetch()} />
  const org = q.data
  return <section className="mt-8">
    <h2 className="text-xl font-semibold break-words">{org.name}</h2>
    {org.role === 'OWNER' && <>
      <OneField label="New name" button="Rename" save={name => api(`/organizations/${id}`, 'PUT', { name })} />
      <OneField label="Member’s email" button="Add member" type="email" save={email => api(`/organizations/${id}/members`, 'POST', { email })} />
    </>}
    <DataTable rows={org.members} rowKey={m => m.id} empty="No members yet."
      columns={[{ header: 'Name', cell: m => m.name }, { header: 'Email', cell: m => m.email }, { header: 'Role', cell: m => m.role === 'OWNER' ? 'Owner' : 'Member' }]} />
  </section>
}

export default function OrganizationSettings() {
  const q = useQuery({ queryKey: ['orgs'], queryFn: () => api<Summary[]>('/organizations') })
  return <div className="p-4 sm:p-8">
    <Profile />
    <PageHeader title="Organizations" />
    <OneField label="Organization name" button="Create organization" save={name => api('/organizations', 'POST', { name })} />
    {q.isPending ? <Loading /> : q.isError ? <ErrorState message={q.error.message} onRetry={() => q.refetch()} />
      : q.data.length === 0 ? <p className="text-slate-600">Create your first organization above.</p>
      : q.data.map(o => <Organization key={o.id} id={o.id} />)}
  </div>
}
