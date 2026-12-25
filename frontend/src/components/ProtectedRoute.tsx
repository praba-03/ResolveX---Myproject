import { useEffect } from 'react'
import { Navigate, Outlet, useLocation } from 'react-router-dom'
import {
  getAuthenticatedRole,
  hasValidStoredToken,
  type UserRole,
} from '../services/auth'
import AccessDeniedPage from './AccessDeniedPage'

interface ProtectedRouteProps {
  allowedRoles?: UserRole[]
}

function ProtectedRoute({ allowedRoles }: ProtectedRouteProps) {
  const location = useLocation()
  const isAuthorized = hasValidStoredToken()

  useEffect(() => {
    const handlePageShow = () => {
      if (!hasValidStoredToken()) {
        window.location.replace('/login')
      }
    }

    window.addEventListener('pageshow', handlePageShow)
    return () => window.removeEventListener('pageshow', handlePageShow)
  }, [])

  if (!isAuthorized) {
    return <Navigate to="/login" replace state={{ from: location }} />
  }

  const role = getAuthenticatedRole()
  if (allowedRoles && (!role || !allowedRoles.includes(role))) {
    return <AccessDeniedPage />
  }

  return <Outlet />
}

export default ProtectedRoute
