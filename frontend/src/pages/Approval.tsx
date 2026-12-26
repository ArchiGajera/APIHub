import { useMutation, useQuery } from '@tanstack/react-query'
import { api, queryClient } from '../api'
import Admin from './Admin'
import DataTable from '../components/DataTable'
import { Button, ErrorState, Loading, PageHeader } from '../components/ui'

type Pending = { id: string; name: string; slug: string; description: string }

export default function Approval() {
  const q = useQuery({ queryKey: ['pending'], queryFn: () => api<Pending[]>('/admin/apis') })
  const decide = useMutation({ mutationFn: ([id, approve]: [string, boolean]) => api(`/admin/apis/${id}/approval`, 'PATCH', { approve }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['pending'] }) })
  if (q.isPending) return <Loading />
  if (q.isError) return <div className="p-4"><ErrorState message={q.error.message} onRetry={() => q.refetch()} /></div>
  return <><div className="p-4 sm:p-8"><PageHeader title="API approval" />
    {decide.isError && <p role="alert" className="text-red-700">{decide.error.message}</p>}
    <DataTable rows={q.data} rowKey={a => a.id} empty="Nothing is waiting for review." columns={[
      { header: 'Name', cell: a => a.name }, { header: 'URL name', cell: a => a.slug }, { header: 'Description', cell: a => a.description },
      { header: 'Decision', cell: a => <span className="flex flex-wrap gap-2">
        <Button disabled={decide.isPending} onClick={() => decide.mutate([a.id, true])}>Approve</Button>
        <Button className="!bg-red-700" disabled={decide.isPending} onClick={() => decide.mutate([a.id, false])}>Reject</Button></span> }]} />
  </div><Admin view="apis" /></>
}
