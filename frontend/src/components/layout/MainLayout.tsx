import { useEffect, useRef, useState } from 'react'
import { Link, Outlet, useNavigate } from 'react-router-dom'
import { Bell, CheckCheck, Menu } from 'lucide-react'
import Sidebar from '../Sidebar'
import api from '../../services/api'
import { clearStoredToken, getAuthenticatedRole } from '../../services/auth'
import type { NotificationItem } from '../../features/notifications/NotificationsPage'

const roleLabels = {
  ADMIN: 'Administrator',
  USER: 'User',
  TECHNICIAN: 'Technician',
} as const

function formatShortTime(value: string) {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return date.toLocaleString()
}

function MainLayout() {
  const role = getAuthenticatedRole()
  const navigate = useNavigate()
  const [unreadCount, setUnreadCount] = useState(0)
  const [menuOpen, setMenuOpen] = useState(false)
  const [sidebarOpen, setSidebarOpen] = useState(false)
  const [recent, setRecent] = useState<NotificationItem[]>([])
  const [loadingRecent, setLoadingRecent] = useState(false)
  const popoverRef = useRef<HTMLDivElement | null>(null)

  useEffect(() => {
    let active = true

    const loadUnreadCount = () => {
      api.get<{ unreadCount: number }>('/notifications/unread-count')
        .then((response) => {
          if (active) setUnreadCount(response.data.unreadCount)
        })
        .catch(() => {
          if (active) setUnreadCount(0)
        })
    }

    loadUnreadCount()
    const onUpdated = () => loadUnreadCount()
    window.addEventListener('resolvex:notifications-updated', onUpdated)

    return () => {
      active = false
      window.removeEventListener('resolvex:notifications-updated', onUpdated)
    }
  }, [])

  useEffect(() => {
    if (!menuOpen) return
    const handleOutsideClick = (event: MouseEvent) => {
      if (popoverRef.current && !popoverRef.current.contains(event.target as Node)) {
        setMenuOpen(false)
      }
    }
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setMenuOpen(false)
      }
    }
    document.addEventListener('mousedown', handleOutsideClick)
    document.addEventListener('keydown', handleKeyDown)
    return () => {
      document.removeEventListener('mousedown', handleOutsideClick)
      document.removeEventListener('keydown', handleKeyDown)
    }
  }, [menuOpen])

  const toggleNotifications = () => {
    const nextOpen = !menuOpen
    setMenuOpen(nextOpen)
    if (nextOpen) {
      setLoadingRecent(true)
      api.get<NotificationItem[]>('/notifications')
        .then((response) => {
          setRecent(response.data.slice(0, 6))
          setUnreadCount(response.data.filter((item) => !item.read).length)
        })
        .catch(() => {
          setRecent([])
        })
        .finally(() => {
          setLoadingRecent(false)
        })
    }
  }

  const handleMarkRead = async (id: number) => {
    try {
      const response = await api.patch<NotificationItem>(`/notifications/${id}/read`)
      setRecent((current) => current.map((item) => (item.id === id ? response.data : item)))
      setUnreadCount((count) => Math.max(0, count - 1))
    } catch (error) {
      console.error('Failed to mark notification as read:', error)
    }
  }

  const handleMarkAllRead = async () => {
    try {
      await api.patch('/notifications/read-all')
      const now = new Date().toISOString()
      setRecent((current) => current.map((item) => (item.read ? item : { ...item, read: true, readAt: now })))
      setUnreadCount(0)
    } catch (error) {
      console.error('Failed to mark all notifications as read:', error)
    }
  }

  const handleLogout = () => {
    clearStoredToken()
    navigate('/login', { replace: true })
  }

  return (
    <div className="flex min-h-screen bg-slate-50">
      <Sidebar open={sidebarOpen} onClose={() => setSidebarOpen(false)} />

      <div className="min-w-0 flex-1">
        <header className="flex h-16 items-center justify-between gap-2 border-b border-slate-200 bg-white px-4 sm:px-8">
          <div className="flex min-w-0 items-center gap-3">
            <button
              type="button"
              aria-label="Open navigation menu"
              onClick={() => setSidebarOpen(true)}
              className="rounded-md border border-slate-200 p-2 text-slate-600 hover:bg-slate-50 md:hidden"
            >
              <Menu size={18} />
            </button>
            <h2 className="hidden truncate text-sm font-medium text-slate-500 sm:block">
              IT Service Management
            </h2>
          </div>

          <div className="flex shrink-0 items-center gap-2 sm:gap-4">
            <div className="relative" ref={popoverRef}>
              <button
                type="button"
                aria-label="Notifications"
                onClick={toggleNotifications}
                className="relative rounded-md border border-slate-200 p-2 text-slate-600 hover:bg-slate-50 hover:text-slate-900"
              >
                <Bell size={18} />
                {unreadCount > 0 && (
                  <span className="absolute -right-1.5 -top-1.5 flex h-5 min-w-5 items-center justify-center rounded-full bg-teal-600 px-1 text-[11px] font-semibold text-white">
                    {unreadCount > 99 ? '99+' : unreadCount}
                  </span>
                )}
              </button>

              {menuOpen && (
                <div className="fixed inset-x-3 top-16 z-40 overflow-hidden rounded-xl border border-slate-200 bg-white shadow-lg sm:absolute sm:inset-x-auto sm:right-0 sm:top-auto sm:mt-2 sm:w-96">
                  <div className="flex items-center justify-between border-b border-slate-100 px-4 py-3">
                    <span className="text-sm font-semibold text-slate-900">Notifications</span>
                    <button
                      type="button"
                      onClick={() => void handleMarkAllRead()}
                      disabled={unreadCount === 0}
                      className="inline-flex items-center gap-1 text-xs font-medium text-teal-700 hover:underline disabled:text-slate-400 disabled:no-underline"
                    >
                      <CheckCheck size={13} />
                      Mark all read
                    </button>
                  </div>

                  {loadingRecent ? (
                    <p className="p-5 text-center text-xs text-slate-500">Loading...</p>
                  ) : recent.length === 0 ? (
                    <p className="p-5 text-center text-xs text-slate-500">No notifications yet.</p>
                  ) : (
                    <ul className="max-h-80 divide-y divide-slate-100 overflow-y-auto">
                      {recent.map((item) => (
                        <li
                          key={item.id}
                          className={`px-4 py-3 ${item.read ? 'bg-white' : 'bg-teal-50/60'}`}
                        >
                          <div className="flex items-start justify-between gap-2">
                            <p className="text-xs font-semibold text-slate-900">{item.title}</p>
                            {!item.read && (
                              <button
                                type="button"
                                onClick={() => void handleMarkRead(item.id)}
                                className="shrink-0 text-[11px] font-medium text-teal-700 hover:underline"
                              >
                                Mark read
                              </button>
                            )}
                          </div>
                          <p className="mt-1 text-xs text-slate-600">{item.message}</p>
                          <div className="mt-1.5 flex items-center justify-between text-[11px] text-slate-400">
                            <span>{formatShortTime(item.createdAt)}</span>
                            {item.incidentId !== null && (
                              <Link
                                to={`/incidents/${item.incidentId}`}
                                onClick={() => setMenuOpen(false)}
                                className="font-medium text-teal-700 hover:underline"
                              >
                                INC-{item.incidentId}
                              </Link>
                            )}
                          </div>
                        </li>
                      ))}
                    </ul>
                  )}

                  <div className="border-t border-slate-100 bg-slate-50 px-4 py-2.5 text-center">
                    <Link
                      to="/notifications"
                      onClick={() => setMenuOpen(false)}
                      className="text-xs font-semibold text-[#142b4a] hover:underline"
                    >
                      View all notifications
                    </Link>
                  </div>
                </div>
              )}
            </div>

            <span className="text-sm font-semibold text-slate-700">
              {role ? roleLabels[role] : 'Workspace'}
            </span>
            <button
              type="button"
              onClick={handleLogout}
              className="rounded-md border border-slate-300 px-3 py-1.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Logout
            </button>
          </div>
        </header>

        <main className="p-4 sm:p-8">
          <Outlet />
        </main>
      </div>
    </div>
  )
}

export default MainLayout
