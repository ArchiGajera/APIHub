import { useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { api } from '../api'
import { ErrorState, Loading } from '../components/ui'

type DocEntry = { version: string; spec: string; updatedAt: string }
type OpenApiParam = { name?: string; in?: string; required?: boolean; description?: string; schema?: { type?: string } }
type OpenApiOp = {
  summary?: string
  description?: string
  parameters?: OpenApiParam[]
  requestBody?: { content?: Record<string, { schema?: unknown }> }
  responses?: Record<string, { description?: string; content?: Record<string, { schema?: unknown }> }>
}
type ParsedSpec = { info?: { title?: string; version?: string }; paths?: Record<string, Record<string, OpenApiOp>> }

const HTTP_METHODS = ['get', 'post', 'put', 'patch', 'delete']

function parseJsonSpec(raw: string): ParsedSpec | null {
  try {
    const parsed = JSON.parse(raw)
    return parsed && typeof parsed === 'object' ? (parsed as ParsedSpec) : null
  } catch {
    return null
  }
}

export default function ApiDocs({ apiId }: { apiId: string }) {
  const q = useQuery({
    queryKey: ['market', apiId, 'docs'],
    queryFn: () => api<DocEntry[]>(`/marketplace/apis/${apiId}/documentation`),
  })
  const [selected, setSelected] = useState('')

  if (q.isPending) return <Loading />
  if (q.isError) return <ErrorState message={q.error.message} onRetry={() => q.refetch()} />
  if (!q.data.length) {
    return <section className="mt-8"><h2 className="text-xl font-semibold">API documentation</h2>
      <p className="mt-2 text-sm text-slate-600">No OpenAPI specification has been published yet.</p></section>
  }

  const active = q.data.find(d => d.version === selected) ?? q.data[0]
  const parsed = parseJsonSpec(active.spec)
  const operations = parsed?.paths
    ? Object.entries(parsed.paths).flatMap(([path, methods]) =>
        HTTP_METHODS.filter(m => methods?.[m] && typeof methods[m] === 'object')
          .map(m => ({ method: m.toUpperCase(), path, op: methods[m] })))
    : []

  return <section className="mt-8 space-y-4">
    <div className="flex flex-wrap items-center justify-between gap-2">
      <h2 className="text-xl font-semibold">API documentation</h2>
      {q.data.length > 1 && <select aria-label="Documentation version" value={active.version}
        onChange={e => setSelected(e.target.value)}
        className="min-h-11 rounded-md border border-slate-300 bg-white px-3">
        {q.data.map(d => <option key={d.version} value={d.version}>{d.version}</option>)}
      </select>}
    </div>

    {parsed?.info?.title && <p className="text-sm text-slate-600">
      Specification: <strong>{parsed.info.title}</strong>{parsed.info.version ? ` (${parsed.info.version})` : ''}
    </p>}

    {!parsed && <p className="text-sm text-slate-600">YAML specification provided. Expand the raw specification below to inspect it.</p>}

    {operations.length > 0 && <div className="space-y-3">
      {operations.map(({ method, path, op }) => <details key={`${method}-${path}`} className="rounded-lg border border-slate-200 bg-white p-3">
        <summary className="cursor-pointer break-all font-medium">
          <span className="mr-2 rounded bg-slate-100 px-2 py-0.5 text-sm font-semibold">{method}</span>
          <code>{path}</code>
          {op.summary && <span className="ml-2 font-normal text-slate-600">{op.summary}</span>}
        </summary>
        <div className="mt-3 space-y-3 border-t border-slate-100 pt-3 text-sm">
          {op.description && <p className="break-words text-slate-700">{op.description}</p>}
          {op.parameters && op.parameters.length > 0 && <div>
            <h3 className="font-semibold">Parameters</h3>
            <ul className="mt-1 space-y-1">
              {op.parameters.map((p, i) => <li key={`${p.name ?? i}-${p.in ?? ''}`} className="break-words">
                <code>{p.name}</code> ({p.in}{p.schema?.type ? `, ${p.schema.type}` : ''}{p.required ? ', required' : ''})
                {p.description ? ` — ${p.description}` : ''}
              </li>)}
            </ul>
          </div>}
          {op.requestBody?.content && <div>
            <h3 className="font-semibold">Request body</h3>
            {Object.entries(op.requestBody.content).map(([type, media]) => <div key={type} className="mt-1">
              <p className="text-slate-600"><code>{type}</code></p>
              {media.schema !== undefined && <pre className="mt-1 max-h-64 overflow-auto rounded bg-ink p-2 text-xs text-white">{JSON.stringify(media.schema, null, 2)}</pre>}
            </div>)}
          </div>}
          {op.responses && <div>
            <h3 className="font-semibold">Responses</h3>
            <ul className="mt-1 space-y-2">
              {Object.entries(op.responses).map(([code, resp]) => <li key={code} className="break-words">
                <strong>{code}</strong>{resp.description ? `: ${resp.description}` : ''}
                {resp.content && Object.entries(resp.content).map(([type, media]) => media.schema !== undefined && <div key={type} className="mt-1">
                  <p className="text-slate-600"><code>{type}</code></p>
                  <pre className="mt-1 max-h-64 overflow-auto rounded bg-ink p-2 text-xs text-white">{JSON.stringify(media.schema, null, 2)}</pre>
                </div>)}
              </li>)}
            </ul>
          </div>}
        </div>
      </details>)}
    </div>}

    <details className="rounded-lg border border-slate-200 bg-white p-3">
      <summary className="cursor-pointer font-medium">Raw OpenAPI specification ({active.version})</summary>
      <pre className="mt-2 max-h-96 overflow-auto rounded bg-ink p-3 text-xs text-white">{active.spec}</pre>
    </details>
  </section>
}
