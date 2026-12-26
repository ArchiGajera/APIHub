import { useSession } from '../session'

export default function Profile() {
  const { user } = useSession()
  if (!user) return null
  return <section className="mb-8"><h2 className="text-xl font-semibold">Your profile</h2>
    <dl className="mt-2 break-words">{[['Name', user.name], ['Email', user.email], ['Role', user.role.toLowerCase()]].map(([k, v]) =>
      <div key={k} className="flex flex-wrap gap-2"><dt className="font-semibold">{k}:</dt><dd className="min-w-0 break-all">{v}</dd></div>)}</dl>
    <p className="text-sm text-slate-600">Editing your profile isn’t available yet.</p>
  </section>
}
