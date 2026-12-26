import { useMutation, useQuery } from '@tanstack/react-query'
import { api, queryClient } from '../api'
import { ErrorState, Loading, PageHeader } from '../components/ui'

type Note = { id: number; message: string; at: string; read: boolean }

export default function Notifications() {
  const q = useQuery({ queryKey: ['notifications'], queryFn: () => api<Note[]>('/notifications') })
  const read = useMutation({ mutationFn: (id: number) => api(`/notifications/${id}/read`, 'PATCH'), onSuccess: () => queryClient.invalidateQueries({ queryKey: ['notifications'] }) })
  if (q.isPending) return <Loading />
  if (q.isError) return <div className="p-4"><ErrorState message={q.error.message} onRetry={() => q.refetch()} /></div>
  return <div className="max-w-3xl p-4 sm:p-8"><PageHeader title="Notifications" />
    {read.isError && <p role="alert" className="text-red-700">{read.error.message}</p>}
    {q.data.length === 0 && <p className="mt-4 text-slate-600">Nothing new.</p>}
    <ul>{q.data.map(n => <li key={n.id} className={`mt-3 flex flex-wrap items-center gap-2 rounded-lg border border-slate-200 p-3 ${n.read ? '' : 'bg-white font-semibold'}`}>
      <span className="min-w-0 flex-1 break-words">{n.message}<span className="block text-sm font-normal text-slate-600">{new Date(n.at).toLocaleString()}</span></span>
      {!n.read && <button className="min-h-11 px-2 underline" onClick={() => read.mutate(n.id)}>Mark read</button>}</li>)}</ul>
  </div>
}
