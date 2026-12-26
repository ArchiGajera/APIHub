import { useEffect, type ReactNode } from 'react'
import { Navigate } from 'react-router-dom'
import { home, restore, useSession, type User } from '../session'
import { Loading } from './ui'

/** UX only; the server enforces access. */
export default function RequireRole({ role, children }: { role: User['role']; children: ReactNode }) {
  const { loading, user } = useSession()
  useEffect(() => { if (loading) void restore() }, [loading])
  if (loading) return <Loading />
  if (!user) return <Navigate to="/login" replace />
  return user.role === role ? children : <Navigate to={home(user.role)} replace />
}
