import { useState, type FormEvent } from 'react'
import { Button, PageHeader } from '../components/ui'

type Result = { sent: string; status: number; ms: number; headers: string; body: string }
const box = 'mt-1 min-h-11 w-full rounded-md border border-slate-300 bg-white px-3 py-2'
const mask = (key: string) => `${key.slice(0, 12)}••••`

/** Calls only this site's gateway, so every security check applies. The key stays in component state. */
export default function Explorer() {
  const [method, setMethod] = useState('GET')
  const [path, setPath] = useState('/gateway/')
  const [key, setKey] = useState('')
  const [body, setBody] = useState('')
  const [result, setResult] = useState<Result | null>(null)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const hasBody = method !== 'GET' && method !== 'DELETE'

  async function send(e: FormEvent) {
    e.preventDefault()
    setError(''); setResult(null)
    const url = new URL(path, location.origin)
    if (url.origin !== location.origin || !url.pathname.startsWith('/gateway/')) return setError('The path must start with /gateway/.')
    const headers: Record<string, string> = { 'X-API-Key': key, ...(hasBody ? { 'Content-Type': 'application/json' } : {}) }
    setBusy(true)
    const started = performance.now()
    try {
      const res = await fetch(url.pathname + url.search, { method, headers, body: hasBody && body ? body : undefined, credentials: 'omit' })
      const text = await res.text()
      setResult({ status: res.status, ms: Math.round(performance.now() - started), body: text,
        headers: [...res.headers].map(([k, v]) => `${k}: ${v}`).join('\n'),
        sent: [`${method} ${url.pathname + url.search}`, `X-API-Key: ${mask(key)}`, ...(hasBody ? ['Content-Type: application/json', '', body] : [])].join('\n') })
    } catch { setError('Can’t reach the gateway. Check your connection.') }
    setBusy(false)
  }

  const block = (title: string, content: string) => <section><h2 className="font-semibold">{title}</h2>
    <pre className="mt-1 max-h-96 overflow-auto rounded-lg bg-ink p-3 text-sm text-white">{content || '(empty)'}</pre></section>

  return <div className="max-w-3xl space-y-4 p-4 sm:p-8">
    <PageHeader title="API explorer" />
    <form onSubmit={send} className="space-y-3">
      <label className="block">Method<select className={box} value={method} onChange={e => setMethod(e.target.value)}>
        {['GET', 'POST', 'PUT', 'PATCH', 'DELETE'].map(m => <option key={m}>{m}</option>)}</select></label>
      <label className="block">Gateway path<input required className={box} value={path} onChange={e => setPath(e.target.value)} /></label>
      <label className="block">API key<input required type="password" autoComplete="off" className={box} value={key} onChange={e => setKey(e.target.value)} /></label>
      {hasBody && <label className="block">JSON body<textarea rows={4} className={box} value={body} onChange={e => setBody(e.target.value)} /></label>}
      <Button type="submit" disabled={busy}>{busy ? 'Sending…' : 'Send request'}</Button>
      <p className="text-sm text-slate-600">Test requests count against your quota.</p>
    </form>
    {error && <p role="alert" className="text-red-700">{error}</p>}
    {result && <>{block('Request', result.sent)}<p role="status">Status {result.status}, {result.ms} ms</p>{block('Response headers', result.headers)}{block('Response body', result.body)}</>}
  </div>
}
