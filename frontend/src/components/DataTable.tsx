import type { ReactNode } from 'react'
export type Column<T> = { header: string; cell: (row: T) => ReactNode }
type Props<T> = { columns: Column<T>[]; rows: T[]; rowKey: (row: T) => string; empty: string }

/** Table from 768 px up; stacked cards on phones. */
export default function DataTable<T>({ columns, rows, rowKey, empty }: Props<T>) {
  if (!rows.length) return <p className="rounded-lg border border-dashed border-slate-300 bg-white p-6 text-slate-600">{empty}</p>
  return <table className="w-full text-left max-md:block">
    <thead className="max-md:sr-only"><tr>{columns.map(c => <th key={c.header} className="p-3">{c.header}</th>)}</tr></thead>
    <tbody className="max-md:block">{rows.map(r => <tr key={rowKey(r)} className="border-t border-slate-200 bg-white max-md:mb-3 max-md:block max-md:rounded-lg max-md:border">
      {columns.map(c => <td key={c.header} className="p-3 max-md:flex max-md:justify-between max-md:gap-4">
        <span aria-hidden="true" className="font-semibold md:hidden">{c.header}</span><span className="min-w-0 break-words">{c.cell(r)}</span></td>)}
    </tr>)}</tbody>
  </table>
}
