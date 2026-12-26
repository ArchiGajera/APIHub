import { useState, type FormEvent } from 'react'
import { useMutation } from '@tanstack/react-query'
import { api } from '../api'
import { updateUser, useSession, type User } from '../session'
import { Button } from '../components/ui'

const box = 'mt-1 min-h-11 w-full rounded-md border border-slate-300 bg-white px-3'

export default function Profile() {
  const { user } = useSession()
  const [name, setName] = useState(user?.name ?? '')
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [pwError, setPwError] = useState('')

  const saveName = useMutation({
    mutationFn: (trimmed: string) => api<User>('/auth/me', 'PATCH', { name: trimmed }),
    onSuccess: updated => { setName(updated.name); updateUser(updated) },
  })
  const savePassword = useMutation({
    mutationFn: (body: { currentPassword: string; newPassword: string }) => api<void>('/auth/password', 'POST', body),
    onSuccess: () => { setCurrentPassword(''); setNewPassword('') },
  })

  if (!user) return null

  const submitName = (e: FormEvent) => {
    e.preventDefault()
    const trimmed = name.trim()
    if (trimmed) saveName.mutate(trimmed)
  }
  const submitPassword = (e: FormEvent) => {
    e.preventDefault()
    setPwError('')
    if (newPassword.length < 8 || newPassword.length > 72) {
      setPwError('Use 8 to 72 characters for the new password.')
      return
    }
    savePassword.mutate({ currentPassword, newPassword })
  }

  return <section className="mb-8 max-w-2xl space-y-6">
    <div>
      <h2 className="text-xl font-semibold">Your profile</h2>
      <dl className="mt-2 break-words">{[['Name', user.name], ['Email', user.email], ['Role', user.role.toLowerCase()]].map(([k, v]) =>
        <div key={k} className="flex flex-wrap gap-2"><dt className="font-semibold">{k}:</dt><dd className="min-w-0 break-all">{v}</dd></div>)}</dl>
    </div>

    <form onSubmit={submitName} className="rounded-lg border border-slate-200 bg-white p-4">
      <label className="block">Display name
        <input required maxLength={100} value={name} onChange={e => setName(e.target.value)} className={box} />
      </label>
      <div className="mt-3 flex flex-wrap items-center gap-3">
        <Button type="submit" disabled={saveName.isPending || !name.trim()}>Save name</Button>
        {saveName.isError && <p role="alert" className="text-red-700">{saveName.error.message}</p>}
        {saveName.isSuccess && <p role="status" className="text-green-800">Profile updated.</p>}
      </div>
    </form>

    <form onSubmit={submitPassword} className="grid gap-3 rounded-lg border border-slate-200 bg-white p-4 sm:grid-cols-2">
      <h3 className="font-semibold sm:col-span-2">Change password</h3>
      <label className="block">Current password
        <input required type="password" autoComplete="current-password" value={currentPassword} onChange={e => setCurrentPassword(e.target.value)} className={box} />
      </label>
      <label className="block">New password
        <input required type="password" autoComplete="new-password" minLength={8} maxLength={72} value={newPassword} onChange={e => setNewPassword(e.target.value)} className={box} />
      </label>
      <div className="flex flex-wrap items-center gap-3 sm:col-span-2">
        <Button type="submit" disabled={savePassword.isPending || !currentPassword || !newPassword}>Update password</Button>
        {(pwError || savePassword.isError) && <p role="alert" className="text-red-700">{pwError || savePassword.error?.message}</p>}
        {savePassword.isSuccess && <p role="status" className="text-green-800">Password updated. Other sessions were signed out.</p>}
      </div>
    </form>
  </section>
}
