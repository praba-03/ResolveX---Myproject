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

  if (!hasValidStoredToken()) {
    return <Navigate to="/login" replace state={{ from: location }} />
  }

  const role = getAuthenticatedRole()
  if (allowedRoles && (!role || !allowedRoles.includes(role))) {
    return <AccessDeniedPage />
  }

  return <Outlet />
}

export default ProtectedRoute
