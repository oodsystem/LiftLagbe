import { Navigate, Outlet } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'
import type { UserRole } from '../types/auth'
import ErrorState from '../components/ErrorState'
import LoadingState from '../components/LoadingState'

interface ProtectedRouteProps {
  allowedRoles: UserRole[]
}

export default function ProtectedRoute({ allowedRoles }: ProtectedRouteProps) {
  const { user, token, isLoading, authError, retryAuth } = useAuth()

  if (!token) {
    return <Navigate to="/login" replace />
  }
  if (isLoading) {
    return <LoadingState label="Verifying your session..." />
  }
  if (authError && !user) {
    return (
      <div className="mx-auto mt-10 max-w-xl">
        <ErrorState message={authError} />
        <button
          type="button"
          onClick={retryAuth}
          className="mt-4 rounded-xl bg-orange-700 px-4 py-2 text-sm font-semibold text-white hover:bg-orange-800"
        >
          Retry
        </button>
      </div>
    )
  }
  if (!user) {
    return <Navigate to="/login" replace />
  }
  if (!allowedRoles.some((role) => user.roles.includes(role))) {
    return <Navigate to="/" replace />
  }
  return <Outlet />
}
