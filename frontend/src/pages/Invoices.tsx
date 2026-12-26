import { useQuery } from '@tanstack/react-query'
import { api } from '../api'
import DataTable from '../components/DataTable'

type Invoice = { id: number; api: string; amountCents: number; at: string }

export default function Invoices() {
  const q = useQuery({ queryKey: ['access', 'invoices'], queryFn: () => api<Invoice[]>('/invoices') })
  return <section className="mt-8"><h2 className="text-xl font-semibold">Demo invoices</h2>
    <p className="text-sm text-slate-600">Simulated billing: no money is charged.</p>
    {q.isError ? <p role="alert">{q.error.message}</p> : <DataTable rows={q.data ?? []} rowKey={i => String(i.id)} empty="No invoices yet." columns={[
      { header: 'API', cell: i => i.api }, { header: 'Amount', cell: i => `$${(i.amountCents / 100).toFixed(2)}` }, { header: 'Date', cell: i => new Date(i.at).toLocaleDateString() }]} />}
  </section>
}
