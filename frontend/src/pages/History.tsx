import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { api } from '../api'
import DataTable from '../components/DataTable'
import { Button, ErrorState, Loading, PageHeader } from '../components/ui'

type Row = { id: number; at: string; api: string; method: string; path: string; status: number; ms: number; total: number }

export default function History() {
  const [page, setPage] = useState(0)
  const q = useQuery({ queryKey: ['history', page], queryFn: () => api<Row[]>(`/analytics/usage?page=${page}`) })
  if (q.isPending) return <Loading />
  if (q.isError) return <div className="p-4"><ErrorState message={q.error.message} onRetry={() => q.refetch()} /></div>
  const total = q.data[0]?.total ?? 0
  return <div className="space-y-4 p-4 sm:p-8"><PageHeader title="Request history" />
    <DataTable rows={q.data} rowKey={r => String(r.id)} empty="No requests yet." columns={[
      { header: 'Time', cell: r => new Date(r.at).toLocaleString() }, { header: 'API', cell: r => r.api },
      { header: 'Request', cell: r => `${r.method} ${r.path}` }, { header: 'Status', cell: r => r.status }, { header: 'Time taken', cell: r => `${r.ms} ms` }]} />
    <div className="flex gap-3"><Button disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</Button>
      <Button disabled={(page + 1) * 20 >= total} onClick={() => setPage(page + 1)}>Next</Button></div>
  </div>
}
