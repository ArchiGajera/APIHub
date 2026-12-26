import type { ButtonHTMLAttributes, ReactNode } from 'react'

export function Button({ className = '', type = 'button', ...props }: ButtonHTMLAttributes<HTMLButtonElement>) {
  return <button type={type} className={`min-h-11 rounded-md bg-accent px-5 font-semibold text-white disabled:opacity-50 ${className}`} {...props} />
}
export function PageHeader({ title, action }: { title: string; action?: ReactNode }) {
  return <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
    <h1 className="text-2xl font-semibold">{title}</h1>{action}</div>
}
export function MetricCard({ label, value }: { label: string; value: string | number }) {
  return <div className="rounded-lg border border-slate-200 bg-white p-4"><p className="text-sm text-slate-600">{label}</p><p className="mt-1 text-3xl font-semibold">{value}</p></div>
}
const tones = { success: 'bg-green-100 text-green-800', warning: 'bg-amber-100 text-amber-900', error: 'bg-red-100 text-red-800' }
export function StatusBadge({ tone, children }: { tone: keyof typeof tones; children: ReactNode }) {
  return <span className={`rounded-full px-2 py-1 text-sm ${tones[tone]}`}>{children}</span>
}
export const Loading = () => <p role="status" className="p-6 text-slate-600">Loading…</p>
export function ErrorState({ message, onRetry }: { message: string; onRetry: () => void }) {
  return <div role="alert" className="rounded-lg border border-red-200 bg-red-50 p-4"><p className="mb-3 text-red-800">{message}</p><Button onClick={onRetry}>Try again</Button></div>
}
