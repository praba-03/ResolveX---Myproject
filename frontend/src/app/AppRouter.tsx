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
import PriorityManagementPage from '../features/priorities/PriorityManagementPage'
import NotificationsPage from '../features/notifications/NotificationsPage'
import AboutPage from '../pages/AboutPage'
import WelcomePage from '../pages/WelcomePage'

function AppRouter() {
  return (
    <BrowserRouter>
      <Routes>
        <Route path="/" element={<WelcomePage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />

        <Route element={<ProtectedRoute />}>
          <Route element={<MainLayout />}>
            <Route path="/dashboard" element={<DashboardPage />} />
            <Route path="/incidents" element={<IncidentListPage />} />
            <Route path="/incidents/:id" element={<IncidentDetailsPage />} />
            <Route path="/notifications" element={<NotificationsPage />} />

            <Route element={<ProtectedRoute allowedRoles={['ADMIN', 'USER']} />}>
              <Route path="/incidents/new" element={<CreateIncidentPage />} />
            </Route>

            <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
              <Route path="/users" element={<UsersPage />} />
              <Route path="/teams" element={<TeamsPage />} />
              <Route path="/reports" element={<ReportsPage />} />
              <Route path="/priorities" element={<PriorityManagementPage />} />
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
