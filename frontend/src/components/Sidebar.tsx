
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

function Sidebar() {
  const role = getAuthenticatedRole()
  const visibleNavigation = navigation.filter((item) =>
    role ? item.roles.includes(role as UserRole) : false,
  )

  return (
    <aside className="flex min-h-screen w-64 flex-col bg-slate-950 px-4 py-6 text-white">
      <div className="mb-10 px-3 text-2xl font-bold tracking-tight">
        Resolve<span className="text-teal-400">X</span>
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
  )
}

export default Sidebar
