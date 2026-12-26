
import { useEffect } from 'react'
import { NavLink } from 'react-router-dom'
import {
  LayoutDashboard,
  AlertCircle,
  Users,
  UsersRound,
  FileBarChart,
  SlidersHorizontal,
  Bell,
  Info,
  X,
} from 'lucide-react'
import {
  getAuthenticatedRole,
  type UserRole,
} from '../services/auth'

const navigation = [
  {
    name: 'Dashboard',
    path: '/dashboard',
    icon: LayoutDashboard,
    roles: ['ADMIN', 'USER', 'TECHNICIAN'],
  },
  {
    name: 'Incidents',
    path: '/incidents',
    icon: AlertCircle,
    roles: ['ADMIN', 'USER', 'TECHNICIAN'],
  },
  {
    name: 'Users',
    path: '/users',
    icon: Users,
    roles: ['ADMIN'],
  },
  {
    name: 'Teams',
    path: '/teams',
    icon: UsersRound,
    roles: ['ADMIN'],
  },
  {
    name: 'Reports',
    path: '/reports',
    icon: FileBarChart,
    roles: ['ADMIN'],
  },
  {
    name: 'Priorities',
    path: '/priorities',
    icon: SlidersHorizontal,
    roles: ['ADMIN'],
  },
  {
    name: 'Notifications',
    path: '/notifications',
    icon: Bell,
    roles: ['ADMIN', 'USER', 'TECHNICIAN'],
  },
  {
    name: 'About',
    path: '/about',
    icon: Info,
    roles: ['ADMIN', 'USER', 'TECHNICIAN'],
  },
]

interface SidebarProps {
  open?: boolean
  onClose?: () => void
}

function Sidebar({ open = false, onClose }: SidebarProps) {
  const role = getAuthenticatedRole()
  const visibleNavigation = navigation.filter((item) =>
    role ? item.roles.includes(role as UserRole) : false,
  )

  useEffect(() => {
    if (!open || !onClose) return
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        onClose()
      }
    }
    document.addEventListener('keydown', handleKeyDown)
    return () => document.removeEventListener('keydown', handleKeyDown)
  }, [open, onClose])

  return (
    <>
      {open && (
        <button
          type="button"
          aria-label="Close navigation menu"
          onClick={onClose}
          className="fixed inset-0 z-30 bg-slate-950/50 md:hidden"
        />
      )}
      <aside
        className={`fixed inset-y-0 left-0 z-40 flex min-h-screen w-64 flex-col bg-slate-950 px-4 py-6 text-white transition-transform md:static md:translate-x-0 ${
          open ? 'translate-x-0' : '-translate-x-full'
        }`}
      >
        <div className="mb-10 flex items-center justify-between px-3">
          <div className="text-2xl font-bold tracking-tight">
            Resolve<span className="text-teal-400">X</span>
          </div>
          <button
            type="button"
            aria-label="Close sidebar"
            onClick={onClose}
            className="rounded-md p-1 text-slate-400 hover:bg-slate-800 hover:text-white md:hidden"
          >
            <X size={20} />
          </button>
        </div>

        <p className="mb-3 px-3 text-xs font-semibold uppercase tracking-wider text-slate-500">
          Workspace
        </p>

        <nav className="space-y-1">
          {visibleNavigation.map((item) => {
            const Icon = item.icon

            return (
              <NavLink
                key={item.path}
                to={item.path}
                onClick={onClose}
                className={({ isActive }) =>
                  `flex items-center gap-3 rounded-lg px-3 py-3 text-sm font-medium transition-colors ${
                    isActive
                      ? 'bg-teal-600 text-white'
                      : 'text-slate-400 hover:bg-slate-800 hover:text-white'
                  }`
                }
              >
                <Icon size={19} />
                {item.name}
              </NavLink>
            )
          })}
        </nav>
      </aside>
    </>
  )
}

export default Sidebar
