import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Link, useNavigate } from 'react-router-dom'
import { queryClient } from '../../api'
import { home, setSession } from '../../session'
import { Button } from '../../components/ui'

const login = z.object({ email: z.email('Enter a valid email'), password: z.string().min(1, 'Enter your password') })
const register = login.extend({
  name: z.string().trim().min(1, 'Enter your name').max(100),
  password: z.string().min(8, 'Use at least 8 characters').max(72, 'Use at most 72 characters'),
  role: z.enum(['CONSUMER', 'PROVIDER']),
})
type Values = z.infer<typeof register>
const input = 'mt-1 min-h-11 w-full rounded-md border border-slate-300 bg-white px-3'

export default function AuthForm({ mode }: { mode: 'login' | 'register' }) {
  const isNew = mode === 'register'
  const navigate = useNavigate()
  const [failure, setFailure] = useState('')
  const { register: field, handleSubmit, formState: { errors, isSubmitting } } = useForm<Values>({
    resolver: zodResolver(isNew ? register : login) as never, defaultValues: { role: 'CONSUMER' },
  })
  const submit = handleSubmit(async values => {
    setFailure('')
    try {
      const res = await fetch(`/api/v1/auth/${mode}`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(values) })
      if (!res.ok) throw new Error((await res.json().catch(() => null))?.message ?? 'The server couldn’t complete this. Try again later.')
      if (isNew) return navigate('/login')
      const data = await res.json()
      queryClient.clear()
      setSession(data)
      navigate(home(data.user.role))
    } catch (e) {
      setFailure(e instanceof TypeError ? 'Can’t reach the server. Check your connection.' : (e as Error).message)
    }
  })
  const text = (name: 'name' | 'email' | 'password', label: string, type: string) => <label className="block">{label}
    <input type={type} className={input} aria-invalid={!!errors[name]} {...field(name)} />
    {errors[name] && <span className="text-sm text-red-700">{errors[name].message}</span>}</label>

  return <main className="mx-auto max-w-sm px-4 py-10">
    <h1 className="mb-6 text-2xl font-semibold">{isNew ? 'Create your account' : 'Log in'}</h1>
    <form onSubmit={submit} noValidate className="space-y-4">
      {isNew && text('name', 'Name', 'text')}
      {text('email', 'Email', 'email')}
      {text('password', 'Password', 'password')}
      {isNew && <label className="block">I want to<select className={input} {...field('role')}><option value="CONSUMER">Use APIs</option><option value="PROVIDER">Publish APIs</option></select></label>}
      {failure && <p role="alert" className="text-red-700">{failure}</p>}
      <Button type="submit" disabled={isSubmitting} className="w-full">{isNew ? 'Create account' : 'Log in'}</Button>
    </form>
    <Link className="mt-4 inline-block py-2 text-accent underline" to={isNew ? '/login' : '/register'}>{isNew ? 'Log in instead' : 'Create an account'}</Link>
  </main>
}
