
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom'
import MainLayout from '../components/layout/MainLayout'
import ProtectedRoute from '../components/ProtectedRoute'
import LoginPage from '../features/auth/LoginPage'
import RegisterPage from '../features/auth/RegisterPage'
import DashboardPage from '../features/dashboard/DashboardPage'
import IncidentListPage from '../features/incidents/IncidentListPage'
import CreateIncidentPage from '../features/incidents/CreateIncidentPage'
import IncidentDetailsPage from '../features/incidents/IncidentDetailsPage'
import UsersPage from '../features/users/UsersPage'
import TeamsPage from '../features/teams/TeamsPage'
import ReportsPage from '../features/reports/ReportsPage'
import AboutPage from '../pages/AboutPage'

function AppRouter() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />

        <Route element={<ProtectedRoute />}>
          <Route element={<MainLayout />}>
            <Route path="/" element={<DashboardPage />} />
            <Route path="/dashboard" element={<DashboardPage />} />
            <Route path="/incidents" element={<IncidentListPage />} />
            <Route path="/incidents/:id" element={<IncidentDetailsPage />} />

            <Route
              element={
                <ProtectedRoute allowedRoles={['ADMIN', 'USER']} />
              }
            >
              <Route path="/incidents/new" element={<CreateIncidentPage />} />
            </Route>

            <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
              <Route path="/users" element={<UsersPage />} />
              <Route path="/teams" element={<TeamsPage />} />
              <Route path="/reports" element={<ReportsPage />} />
            </Route>

            <Route path="/about" element={<AboutPage />} />
          </Route>
        </Route>

        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  )
}

export default AppRouter
