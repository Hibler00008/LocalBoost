import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from './AuthContext'

export default function ProtectedRoute({ roles }) {
  const { user, loading } = useAuth()
  const location = useLocation()
  if (loading) return <div className="mx-auto max-w-5xl px-5 py-20 text-center text-slate-500">Loading your account…</div>
  if (!user) return <Navigate to="/login" replace state={{ from: location }} />
  if (roles && !roles.includes(user.role)) return <Navigate to={user.role === 'BUSINESS' ? '/campaigns/mine' : '/applications/mine'} replace />
  return <Outlet />
}
