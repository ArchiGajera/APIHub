import { useRef, useState } from 'react'
import { Link, NavLink, Outlet } from 'react-router-dom'
import { Menu, X } from 'lucide-react'
import { logout } from '../session'
import { queryClient } from '../api'
import type { Section } from '../components/nav'

function Nav({ section, onPick }: { section: Section; onPick?: () => void }) {
  return <nav aria-label={section.name} className="flex flex-col gap-1">
    {section.pages.map(([path, label]) => <NavLink key={path} end to={path ? `${section.base}/${path}` : section.base} onClick={onPick}
      className={({ isActive }) => `flex min-h-11 items-center rounded-md px-3 ${isActive ? 'bg-accent text-white' : 'text-slate-300 hover:bg-white/10'}`}>{label}</NavLink>)}
  </nav>
}

export default function AppShell({ section }: { section: Section }) {
  const drawer = useRef<HTMLDialogElement>(null)
  const [failed, setFailed] = useState(false)
  const close = () => drawer.current?.close()
  const brand = <Link to="/" className="mb-4 block px-3 text-xl font-semibold text-white">APIHub</Link>
  return <div className="min-h-dvh lg:grid lg:grid-cols-[15rem_1fr]">
    <aside className="sticky top-0 hidden h-dvh overflow-y-auto bg-ink p-4 lg:block">{brand}<Nav section={section} /></aside>
    <dialog ref={drawer} className="m-0 h-dvh max-h-none w-72 max-w-[85vw] bg-ink p-4 backdrop:bg-black/50">
      <button onClick={close} aria-label="Close menu" className="ml-auto grid size-11 place-items-center text-white"><X /></button>
      {brand}<Nav section={section} onPick={close} />
    </dialog>
    <div className="min-w-0">
      <header className="flex items-center gap-2 border-b border-slate-200 bg-white px-2 py-2 lg:px-8">
        <button onClick={() => drawer.current?.showModal()} aria-label="Open menu" className="grid size-11 place-items-center lg:hidden"><Menu /></button>
        <span className="font-semibold">{section.name} dashboard</span>
        <button onClick={() => logout().then(() => queryClient.clear()).catch(() => setFailed(true))} className="ml-auto min-h-11 px-3 underline">{failed ? 'Retry log out' : 'Log out'}</button>
      </header>
      <main><Outlet /></main>
    </div>
  </div>
}
