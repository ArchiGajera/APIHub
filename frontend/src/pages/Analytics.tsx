import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { api } from '../api'
import DataTable from '../components/DataTable'
import { ErrorState, Loading, MetricCard, PageHeader } from '../components/ui'

type Data = {
  total: number; failed: number; avgMs: number; subscriptions: number; monthlyCents: number
  daily: { day: string; total: number; failed: number }[]
  endpoints: { api: string; method: string; path: string; total: number; avgMs: number }[]
  recent: { at: string; api: string; method: string; path: string; status: number }[]
  subscribers: number; plans: { api: string; plan: string; total: number }[]
  platform: { users: number; providers: number; consumers: number; publishedApis: number; categories: { name: string; total: number }[] } | null
  quotas: { id: string; api: string; quota: number; used: number }[]
}

export default function Analytics({ scope }: { scope: 'consumer' | 'provider' | 'admin' }) {
  const [days, setDays] = useState(30)
  const q = useQuery({ queryKey: ['analytics', scope, days], queryFn: () => api<Data>(`/analytics/${scope}?days=${days}`) })
  const filter = <select aria-label="Date range" value={days} onChange={e => setDays(Number(e.target.value))} className="min-h-11 rounded-md border border-slate-300 bg-white px-3">
    {[7, 30, 90].map(d => <option key={d} value={d}>Last {d} days</option>)}</select>
  if (q.isPending) return <Loading />
  if (q.isError) return <div className="p-4"><ErrorState message={q.error.message} onRetry={() => q.refetch()} /></div>
  const d = q.data
  return <div className="space-y-6 p-4 sm:p-8">
    <PageHeader title="Usage" action={filter} />
    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 xl:grid-cols-4">
      <MetricCard label="Requests" value={d.total} />
      <MetricCard label="Failed" value={d.failed} />
      <MetricCard label="Average response" value={`${d.avgMs} ms`} />
      {scope === 'consumer' ? <MetricCard label="Active subscriptions" value={d.subscriptions} />
        : <MetricCard label="Monthly plan value (demo)" value={`$${(d.monthlyCents / 100).toFixed(2)}`} />}
    </div>
    {d.platform && <><div className="grid grid-cols-1 gap-3 sm:grid-cols-2 xl:grid-cols-4">
      <MetricCard label="Users" value={d.platform.users} /><MetricCard label="Providers" value={d.platform.providers} />
      <MetricCard label="Consumers" value={d.platform.consumers} /><MetricCard label="Published APIs" value={d.platform.publishedApis} /></div>
      <h2 className="text-xl font-semibold">Published APIs by category</h2>
      <DataTable rows={d.platform.categories} rowKey={c => c.name} empty="No published APIs yet." columns={[{ header: 'Category', cell: c => c.name }, { header: 'APIs', cell: c => c.total }]} /></>}
    {scope !== 'consumer' && <><h2 className="text-xl font-semibold">Active subscriptions by plan ({d.subscribers} subscribing organizations)</h2>
      <DataTable rows={d.plans} rowKey={p => p.api + p.plan} empty="No active subscriptions." columns={[{ header: 'API', cell: p => p.api }, { header: 'Plan', cell: p => p.plan }, { header: 'Subscriptions', cell: p => p.total }]} /></>}
    {d.total === 0 ? <p className="text-slate-600">No gateway requests in this period.</p> : <>
      <figure aria-label="Requests per day" className="h-64 rounded-lg border border-slate-200 bg-white p-2">
        <ResponsiveContainer><BarChart data={d.daily}><CartesianGrid strokeDasharray="3 3" /><XAxis dataKey="day" /><YAxis allowDecimals={false} width={40} /><Tooltip />
          <Bar dataKey="total" name="Requests" fill="#3b4fd8" /><Bar dataKey="failed" name="Failed" fill="#b91c1c" /></BarChart></ResponsiveContainer>
      </figure>
      <h2 className="text-xl font-semibold">Top endpoints</h2>
      <DataTable rows={d.endpoints} rowKey={e => e.api + e.method + e.path} empty="No data." columns={[
        { header: 'API', cell: e => e.api }, { header: 'Endpoint', cell: e => `${e.method} ${e.path}` }, { header: 'Requests', cell: e => e.total }, { header: 'Average', cell: e => `${e.avgMs} ms` }]} />
      <h2 className="text-xl font-semibold">Recent requests</h2>
      <DataTable rows={d.recent.map((r, i) => ({ ...r, i }))} rowKey={r => String(r.i)} empty="No data." columns={[
        { header: 'Time', cell: r => new Date(r.at).toLocaleString() }, { header: 'API', cell: r => r.api }, { header: 'Request', cell: r => `${r.method} ${r.path}` }, { header: 'Status', cell: r => r.status }]} />
    </>}
    {d.quotas.length > 0 && <><h2 className="text-xl font-semibold">Quota this month</h2>
      <DataTable rows={d.quotas} rowKey={x => x.id} empty="" columns={[{ header: 'API', cell: x => x.api }, { header: 'Used', cell: x => x.used }, { header: 'Remaining', cell: x => Math.max(0, x.quota - x.used) }]} /></>}
  </div>
}
