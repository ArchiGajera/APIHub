import { useState } from 'react'
import { useMutation, useQuery } from '@tanstack/react-query'
import { api, queryClient } from '../api'
import ActionForm, { type Field } from '../components/ActionForm'
import { Button, ErrorState, Loading, PageHeader, StatusBadge } from '../components/ui'

type Api = { id: string; categoryId: number; name: string; description: string; slug: string; status: string }
type Version = { id: string; version: string; baseUrl: string }
type Endpoint = { id: string; method: string; path: string }

function useList<T>(path: string) { return useQuery({ queryKey: ['apis', path], queryFn: () => api<T[]>(path) }) }

function Endpoints({ base, version }: { base: string; version: Version }) {
  const url = `${base}/versions/${version.id}/endpoints`
  const q = useList<Endpoint>(url)
  const upload = useMutation({ mutationFn: async (file: File) => {
      if (file.size > 500_000) throw new Error('The file is larger than 500 KB.')
      return api<{ added: number }>(`${base}/versions/${version.id}/openapi`, 'POST', { spec: await file.text() })
    }, onSuccess: () => queryClient.invalidateQueries({ queryKey: ['apis'] }) })
  return <div className="my-3 rounded-lg border border-slate-200 bg-white p-4">
    <h4 className="font-semibold break-all">{version.version}: {version.baseUrl}</h4>
    {q.isError && <ErrorState message={q.error.message} onRetry={() => q.refetch()} />}
    <ul>{q.data?.map(e => <li key={e.id} className="break-all py-1"><strong>{e.method}</strong> {e.path}</li>)}</ul>
    <label className="mt-2 block">Import OpenAPI 3 file
      <input type="file" accept=".json,.yaml,.yml" disabled={upload.isPending} className="block min-h-11 w-full min-w-0 py-2"
        onChange={e => { const f = e.target.files?.[0]; if (f) upload.mutate(f); e.target.value = '' }} /></label>
    {upload.isError && <p role="alert" className="text-red-700">{upload.error.message}</p>}
    {upload.data && <p role="status" className="text-green-800">Endpoints added: {upload.data.added}</p>}
    <ActionForm refresh="apis" button="Add endpoint" save={v => api(url, 'POST', v)} fields={[
      { name: 'method', label: 'Method', options: ['GET', 'POST', 'PUT', 'PATCH', 'DELETE'].map(x => [x, x]) },
      { name: 'path', label: 'Path (starts with /)', pattern: '/.*', maxLength: 300 }]} />
  </div>
}

function Manage({ item, categories }: { item: Api; categories: [number, string][] }) {
  const base = `/apis/${item.id}`
  const versions = useList<Version>(`${base}/versions`)
  const [confirming, setConfirming] = useState(false)
  const act = useMutation({ mutationFn: ([path, method]: [string, string]) => api(path, method),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['apis'] }) })
  const live = item.status === 'PUBLISHED' || item.status === 'PENDING'
  return <div className="mt-3 border-t border-slate-200 pt-3">
    <div className="flex flex-wrap gap-2">
      {item.status !== 'SUSPENDED' && <Button disabled={act.isPending} onClick={() => act.mutate([`${base}/${live ? 'unpublish' : 'publish'}`, 'POST'])}>{live ? 'Unpublish' : 'Submit for review'}</Button>}
      {item.status !== 'PUBLISHED' && <Button className="!bg-red-700" disabled={act.isPending} onClick={() => confirming ? act.mutate([base, 'DELETE']) : setConfirming(true)}>{confirming ? 'Confirm delete' : 'Delete'}</Button>}
      {confirming && <Button onClick={() => setConfirming(false)}>Keep API</Button>}
    </div>
    {act.isError && <p role="alert" className="text-red-700">{act.error.message}</p>}
    <ActionForm refresh="apis" button="Save details" save={v => api(base, 'PUT', { ...v, categoryId: Number(v.categoryId) })} fields={details(categories, item)} />
    <h3 className="font-semibold">Add a plan</h3>
    <ActionForm refresh="plans" button="Add plan" save={v => api(`${base}/plans`, 'POST', { name: v.name, priceCents: Math.round(Number(v.price) * 100), monthlyQuota: Number(v.quota), ratePerMinute: Number(v.rate) })} fields={[
      { name: 'name', label: 'Plan name', maxLength: 40 }, { name: 'price', label: 'Monthly price (demo, $)', type: 'number', min: 0, max: 100000, step: '0.01' },
      { name: 'quota', label: 'Requests per month', type: 'number', min: 1, max: 1000000000 }, { name: 'rate', label: 'Requests per minute', type: 'number', min: 1, max: 1000000 }]} />
    <h3 className="font-semibold">Versions</h3>
    {versions.isPending ? <Loading /> : versions.data?.map(v => <Endpoints key={v.id} base={base} version={v} />)}
    <ActionForm refresh="apis" button="Add version" save={v => api(`${base}/versions`, 'POST', v)} fields={[
      { name: 'version', label: 'Version (v1, v2…)', pattern: 'v[0-9]+' }, { name: 'baseUrl', label: 'Base URL', type: 'url', maxLength: 500 }]} />
  </div>
}

const details = (categories: [number, string][], item?: Api): Field[] => [
  { name: 'name', label: 'API name', maxLength: 120, defaultValue: item?.name },
  { name: 'categoryId', label: 'Category', options: categories, defaultValue: item?.categoryId },
  { name: 'description', label: 'Description', maxLength: 2000, defaultValue: item?.description }]

export default function MyApis() {
  const apis = useList<Api>('/apis')
  const categories = useList<{ id: number; name: string }>('/marketplace/categories')
  const orgs = useQuery({ queryKey: ['orgs'], queryFn: () => api<{ id: string; name: string }[]>('/organizations') })
  const [open, setOpen] = useState('')
  const failed = [apis, categories, orgs].find(q => q.isError)
  if (failed) return <div className="p-4"><ErrorState message={failed.error!.message} onRetry={() => failed.refetch()} /></div>
  if (!apis.data || !categories.data || !orgs.data) return <Loading />
  const options = categories.data.map(c => [c.id, c.name] as [number, string])
  return <div className="max-w-3xl p-4 sm:p-8">
    <PageHeader title="My APIs" />
    {apis.data.length === 0 && <p className="mt-3 text-slate-600">You have no APIs yet.</p>}
    {apis.data.map(a => <section key={a.id} className="mt-4 rounded-lg border border-slate-200 bg-white p-4">
      <div className="flex flex-wrap items-center gap-2"><h2 className="min-w-0 break-words text-lg font-semibold">{a.name}</h2>
        <StatusBadge tone={a.status === 'PUBLISHED' ? 'success' : a.status === 'PENDING' || a.status === 'DRAFT' ? 'warning' : 'error'}>{a.status.toLowerCase()}</StatusBadge>
        <button className="ml-auto min-h-11 px-3 underline" aria-expanded={open === a.id} onClick={() => setOpen(open === a.id ? '' : a.id)}>{open === a.id ? 'Close' : 'Manage'}</button></div>
      {open === a.id && <Manage item={a} categories={options} />}
    </section>)}
    <h2 className="mt-8 text-xl font-semibold">Add an API</h2>
    {orgs.data.length === 0 ? <p>Create an organization in Settings first.</p> :
      <ActionForm refresh="apis" button="Create draft" save={v => api('/apis', 'POST', { ...v, categoryId: Number(v.categoryId) })} fields={[
        { name: 'organizationId', label: 'Organization', options: orgs.data.map(o => [o.id, o.name]) },
        { name: 'slug', label: 'URL name (lowercase, hyphens)', pattern: '[a-z0-9]+(-[a-z0-9]+)*', maxLength: 60 }, ...details(options)]} />}
  </div>
}
