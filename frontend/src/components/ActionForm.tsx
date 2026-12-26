import type { FormEvent, InputHTMLAttributes } from 'react'
import { useMutation } from '@tanstack/react-query'
import { queryClient } from '../api'
import { Button } from './ui'

export type Field = InputHTMLAttributes<HTMLInputElement> & { name: string; label: string; options?: [string | number, string][] }
type Props = { fields: Field[]; button: string; save: (values: Record<string, string>) => Promise<unknown>; refresh: string }

export default function ActionForm({ fields, button, save, refresh }: Props) {
  const m = useMutation({ mutationFn: save, onSuccess: () => queryClient.invalidateQueries({ queryKey: [refresh] }) })
  const submit = (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    m.mutate(Object.fromEntries(new FormData(e.currentTarget)) as Record<string, string>)
  }
  const box = 'mt-1 min-h-11 w-full rounded-md border border-slate-300 bg-white px-3'
  return <form onSubmit={submit} className="my-4 grid gap-3 sm:grid-cols-2">
    {fields.map(({ label, options, ...f }) => <label key={f.name} className="block">{label}
      {options ? <select name={f.name} defaultValue={f.defaultValue as string} className={box}>{options.map(([v, t]) => <option key={v} value={v}>{t}</option>)}</select>
        : <input required {...f} className={box} />}</label>)}
    <div className="sm:col-span-2"><Button type="submit" disabled={m.isPending}>{button}</Button>
      {m.isError && <p role="alert" className="text-red-700">{m.error.message}</p>}
      {m.isSuccess && <p role="status" className="text-green-800">Saved.</p>}</div>
  </form>
}
