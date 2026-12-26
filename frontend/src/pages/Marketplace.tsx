import { useQuery } from '@tanstack/react-query'
import { Link, useParams, useSearchParams } from 'react-router-dom'
import Plans from './Plans'
import ApiDocs from './ApiDocs'
import { api } from '../api'
import { Button, ErrorState, Loading } from '../components/ui'

type Item = { id: string; name: string; description: string; category: string; provider: string }
type Detail = { api: Item; slug: string; endpoints: { version: string; method: string; path: string; description: string | null }[] }
const box = 'min-h-11 min-w-0 rounded-md border border-slate-300 bg-white px-3'

export default function Marketplace() {
  const [params, setParams] = useSearchParams()
  const page = Number(params.get('page') ?? 0)
  const set = (key: string, value: string) => { const next = new URLSearchParams(params); next.set(key, value); if (key !== 'page') next.delete('page'); setParams(next, { replace: true }) }
  const categories = useQuery({ queryKey: ['categories'], queryFn: () => api<{ id: number; name: string }[]>('/marketplace/categories') })
  const q = useQuery({ queryKey: ['market', params.toString()], queryFn: () => api<{ items: Item[]; total: number; size: number }>(`/marketplace/apis?${params}`) })
  return <main className="mx-auto max-w-5xl px-4 py-8">
    <Link to="/" className="inline-block py-2 text-accent underline">APIHub home</Link>
    <h1 className="text-3xl font-semibold">API marketplace</h1>
    <div className="my-4 grid gap-2 sm:grid-cols-[1fr_auto_auto]">
      <input type="search" aria-label="Search APIs" placeholder="Search by name or description" className={box} value={params.get('q') ?? ''} onChange={e => set('q', e.target.value)} />
      <select aria-label="Category" className={box} value={params.get('category') ?? '0'} onChange={e => set('category', e.target.value)}>
        <option value="0">All categories</option>{categories.data?.map(c => <option key={c.id} value={c.id}>{c.name}</option>)}</select>
      <select aria-label="Sort" className={box} value={params.get('sort') ?? 'newest'} onChange={e => set('sort', e.target.value)}>
        <option value="newest">Newest</option><option value="name">Name</option></select>
    </div>
    {q.isPending ? <Loading /> : q.isError ? <ErrorState message={q.error.message} onRetry={() => q.refetch()} />
      : q.data.items.length === 0 ? <p className="text-slate-600">No APIs match. Try another search or category.</p>
      : <ul className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">{q.data.items.map(a => <li key={a.id}>
          <Link to={`/marketplace/apis/${a.id}`} className="block h-full rounded-lg border border-slate-200 bg-white p-4 break-words">
            <h2 className="font-semibold">{a.name}</h2><p className="text-sm text-slate-600">{a.category}, by {a.provider}</p><p className="mt-2 line-clamp-3">{a.description}</p></Link></li>)}</ul>}
    {q.data && q.data.total > q.data.size && <div className="mt-6 flex gap-3">
      <Button disabled={page === 0} onClick={() => set('page', String(page - 1))}>Previous</Button>
      <Button disabled={(page + 1) * q.data.size >= q.data.total} onClick={() => set('page', String(page + 1))}>Next</Button></div>}
  </main>
}

export function ApiDetail() {
  const { id } = useParams()
  const q = useQuery({ queryKey: ['market', id], queryFn: () => api<Detail>(`/marketplace/apis/${id}`) })
  if (q.isPending) return <Loading />
  if (q.isError) return <main className="p-4"><ErrorState message={q.error.message} onRetry={() => q.refetch()} /></main>
  const { api: item, slug, endpoints } = q.data
  return <main className="mx-auto max-w-3xl px-4 py-8 break-words">
    <Link to="/marketplace" className="inline-block py-2 text-accent underline">Back to marketplace</Link>
    <h1 className="text-3xl font-semibold">{item.name}</h1><p className="text-slate-600">{item.category}, by {item.provider}</p>
    <p className="my-4 whitespace-pre-line">{item.description}</p>
    <Plans apiId={item.id} />
    <h2 className="mt-8 text-xl font-semibold">Endpoints</h2>
    <p className="text-sm text-slate-600">Call these endpoints with your <code>X-API-Key</code> header or test them from your dashboard API explorer.</p>
    <ul>{endpoints.map(e => <li key={e.version + e.method + e.path} className="mt-3 rounded-lg border border-slate-200 bg-white p-3">
      <code className="break-all"><strong>{e.method}</strong> /gateway/{slug}/{e.version}{e.path}</code>{e.description && <p>{e.description}</p>}</li>)}</ul>
    <ApiDocs apiId={item.id} />
  </main>
}
