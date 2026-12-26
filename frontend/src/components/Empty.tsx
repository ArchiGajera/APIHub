import { PageHeader } from './ui'
export default function Empty({ title }: { title: string }) {
  return <section className="p-4 sm:p-8">
    <PageHeader title={title} />
    <p className="mt-4 rounded-lg border border-dashed border-slate-300 bg-white p-6 text-slate-600">This page isn’t connected to the backend yet.</p>
  </section>
}
