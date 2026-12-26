import { useEffect } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { api } from '../api'
import ActionForm from '../components/ActionForm'
import { restore, useSession } from '../session'

type Plan = { id: string; name: string; priceCents: number; monthlyQuota: number; ratePerMinute: number }

export default function Plans({ apiId }: { apiId: string }) {
  const { loading, user } = useSession()
  useEffect(() => { if (loading) void restore() }, [loading])
  const plans = useQuery({ queryKey: ['plans', apiId], queryFn: () => api<Plan[]>(`/marketplace/apis/${apiId}/plans`) })
  const orgs = useQuery({ queryKey: ['orgs'], enabled: user?.role === 'CONSUMER', queryFn: () => api<{ id: string; name: string }[]>('/organizations') })
  return <section className="mt-8"><h2 className="text-xl font-semibold">Plans</h2>
    <p className="text-sm text-slate-600">Demo billing: no real payments are taken.</p>
    {plans.isError && <p role="alert">{plans.error.message}</p>}
    <ul>{plans.data?.map(p => <li key={p.id} className="mt-2">{p.name}: ${(p.priceCents / 100).toFixed(2)} a month, {p.monthlyQuota} requests, {p.ratePerMinute} a minute</li>)}</ul>
    {!plans.data?.length ? null : user?.role !== 'CONSUMER' ? <Link to="/login" className="inline-block py-2 text-accent underline">Log in as a consumer to subscribe</Link>
      : !orgs.data?.length ? <p>Create an organization in Settings first.</p>
      : <ActionForm refresh="access" button="Subscribe" save={v => api(`/apis/${apiId}/subscribe`, 'POST', v)} fields={[
          { name: 'organizationId', label: 'Organization', options: orgs.data.map(o => [o.id, o.name]) },
          { name: 'planId', label: 'Plan', options: plans.data.map(p => [p.id, p.name]) }]} />}
  </section>
}
