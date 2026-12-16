
import { Outlet } from 'react-router-dom'
import Sidebar from '../Sidebar'
import { getAuthenticatedRole } from '../../services/auth'

const roleLabels = {
  ADMIN: 'Administrator',
  USER: 'User',
  TECHNICIAN: 'Technician',
} as const

function MainLayout() {
  const role = getAuthenticatedRole()

  return (
    <div className="flex min-h-screen bg-slate-50">
      <Sidebar />

      <div className="min-w-0 flex-1">
        <header className="flex h-16 items-center justify-between border-b border-slate-200 bg-white px-8">
          <h2 className="text-sm font-medium text-slate-500">
            IT Service Management
          </h2>

          <span className="text-sm font-semibold text-slate-700">
            {role ? roleLabels[role] : 'Workspace'}
          </span>
        </header>

        <main className="p-8">
          <Outlet />
        </main>
      </div>
    </div>
  )
}

export default MainLayout
