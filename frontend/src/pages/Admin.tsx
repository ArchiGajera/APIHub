import { useMutation, useQuery } from '@tanstack/react-query'
import { api, queryClient } from '../api'
import ActionForm from '../components/ActionForm'
import DataTable, { type Column } from '../components/DataTable'
import { ErrorState, Loading, PageHeader } from '../components/ui'

type Row = Record<string, string | number>
const text = (header: string, key: string): Column<Row> => ({ header, cell: r => r[key] })

function List({ path, columns }: { path: string; columns: Column<Row>[] }) {
  const q = useQuery({ queryKey: ['admin', path], queryFn: () => api<Row[]>(path) })
  if (q.isPending) return <Loading />
  if (q.isError) return <ErrorState message={q.error.message} onRetry={() => q.refetch()} />
  return <DataTable rows={q.data} rowKey={r => String(r.id)} columns={columns} empty="Nothing to show." />
}

export default function Admin({ view }: { view: 'users' | 'subscriptions' | 'organizations' | 'audit-logs' | 'apis' }) {
  const change = useMutation({ mutationFn: ([path, body]: [string, object]) => api(path, 'PATCH', body), onSuccess: () => queryClient.invalidateQueries({ queryKey: ['admin'] }) })
  const action = (label: string, path: string, body: object) => <button className="min-h-11 underline" disabled={change.isPending} onClick={() => change.mutate([path, body])}>{label}</button>
  const views = {
    users: { title: 'Users', path: '/admin/users', columns: [text('Name', 'name'), text('Email', 'email'), text('Status', 'status'),
      { header: 'Action', cell: (r: Row) => r.status === 'ACTIVE' ? action('Suspend', `/admin/users/${r.id}/status`, { status: 'SUSPENDED' }) : action('Restore', `/admin/users/${r.id}/status`, { status: 'ACTIVE' }) }] },
    subscriptions: { title: 'Subscriptions', path: '/admin/subscriptions', columns: [text('Organization', 'organization'), text('API', 'api'), text('Plan', 'plan'), text('Status', 'status')] },
    organizations: { title: 'Organizations', path: '/admin/organizations', columns: [text('Name', 'name'), text('Members', 'members')] },
    'audit-logs': { title: 'Audit logs', path: '/admin/audit-logs', columns: [text('Time', 'at'), text('Admin', 'actor'), text('Action', 'action'), text('Target', 'target')] },
    apis: { title: 'All APIs', path: '/admin/apis/all', columns: [text('Name', 'name'), text('Status', 'status'),
      { header: 'Action', cell: (r: Row) => action(r.status === 'SUSPENDED' ? 'Lift suspension' : 'Suspend', `/admin/apis/${r.id}/suspension`, { suspended: r.status !== 'SUSPENDED' }) }] },
  }
  const v = views[view]
  return <div className="space-y-4 p-4 sm:p-8"><PageHeader title={v.title} />
    {change.isError && <p role="alert" className="text-red-700">{change.error.message}</p>}
    <List path={v.path} columns={v.columns} />
    {view === 'apis' && <><h2 className="text-xl font-semibold">Add a category</h2>
      <ActionForm refresh="categories" button="Add category" save={b => api('/admin/categories', 'POST', b)} fields={[{ name: 'name', label: 'Category name', maxLength: 60 }]} /></>}
  </div>
}
