import { Link } from 'react-router-dom'
import ServerStatus from '../components/ServerStatus'
const steps = ['Check API key', 'Check subscription', 'Apply rate limit and quota', 'Forward to your API', 'Record usage']
export default function Landing() {
  return <main className="mx-auto max-w-5xl px-4 py-10 sm:px-8 sm:py-20">
    <h1 className="max-w-2xl text-4xl font-semibold leading-tight sm:text-6xl">One platform. Every API.</h1>
    <p className="mt-4 max-w-xl text-lg text-slate-600">Publish your API, find others, and call them all through one gateway.</p>
    <div className="mt-8 flex flex-col gap-3 sm:flex-row">
      {[['/register', 'Create an account'], ['/login', 'Log in']].map(([to, label]) => <Link key={to} to={to} className="flex min-h-11 items-center justify-center rounded-md bg-accent px-5 font-semibold text-white">{label}</Link>)}
    </div>
    <p className="mt-4"><Link className="inline-block py-2 text-accent underline" to="/marketplace">Browse APIs</Link></p>
    <nav className="mt-2 flex flex-wrap gap-4">{['features', 'pricing', 'help'].map(p => <Link key={p} to={`/${p}`} className="inline-block py-2 capitalize text-accent underline">{p}</Link>)}</nav>
    <ServerStatus />
    <h2 className="mt-16 text-xl font-semibold">How the gateway will handle each request</h2>
    <ol className="mt-4 grid overflow-hidden rounded-lg bg-ink text-white md:grid-cols-5">
      {steps.map((s, i) => <li key={s} className="border-white/15 p-4 not-first:border-t md:not-first:border-l md:not-first:border-t-0"><span className="block text-sm text-slate-400">{i + 1}</span>{s}</li>)}
    </ol>
  </main>
}
