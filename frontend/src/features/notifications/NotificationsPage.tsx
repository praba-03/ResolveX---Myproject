import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Bell, CheckCheck, RefreshCw } from 'lucide-react'
import api from '../../services/api'

export interface NotificationItem {
  id: number
  incidentId: number | null
  type: string
  title: string
  message: string
  read: boolean
  readAt: string | null
  createdAt: string
}

function formatTimestamp(value: string) {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return date.toLocaleString()
}

function NotificationsPage() {
  const [notifications, setNotifications] = useState<NotificationItem[]>([])
  const [unreadOnly, setUnreadOnly] = useState(false)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [updatingId, setUpdatingId] = useState<number | null>(null)
  const [markingAll, setMarkingAll] = useState(false)

  const fetchNotifications = useCallback(async (onlyUnread: boolean) => {
    const response = await api.get<NotificationItem[]>('/notifications', {
      params: onlyUnread ? { unreadOnly: true } : undefined,
    })
    return response.data
  }, [])

  useEffect(() => {
    let active = true
    fetchNotifications(unreadOnly)
      .then((items) => {
        if (active) {
          setNotifications(items)
          setError('')
        }
      })
      .catch((requestError: unknown) => {
        if (active) {
          console.error('Failed to load notifications:', requestError)
          setError('Unable to load notifications.')
        }
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [fetchNotifications, unreadOnly])

  const handleRefresh = async () => {
    setLoading(true)
    setError('')
    try {
      setNotifications(await fetchNotifications(unreadOnly))
    } catch (requestError) {
      console.error('Failed to refresh notifications:', requestError)
      setError('Unable to load notifications.')
    } finally {
      setLoading(false)
    }
  }

  const handleFilterChange = (nextUnreadOnly: boolean) => {
    if (nextUnreadOnly === unreadOnly) return
    setLoading(true)
    setError('')
    setUnreadOnly(nextUnreadOnly)
  }

  const handleMarkRead = async (id: number) => {
    setUpdatingId(id)
    setError('')
    try {
      const response = await api.patch<NotificationItem>(`/notifications/${id}/read`)
      setNotifications((current) => {
        if (unreadOnly) {
          return current.filter((item) => item.id !== id)
        }
        return current.map((item) => (item.id === id ? response.data : item))
      })
      window.dispatchEvent(new Event('resolvex:notifications-updated'))
    } catch (requestError) {
      console.error('Failed to mark notification as read:', requestError)
      setError('Unable to update notification.')
    } finally {
      setUpdatingId(null)
    }
  }

  const handleMarkAllRead = async () => {
    setMarkingAll(true)
    setError('')
    try {
      await api.patch('/notifications/read-all')
      if (unreadOnly) {
        setNotifications([])
      } else {
        const now = new Date().toISOString()
        setNotifications((current) =>
          current.map((item) => (item.read ? item : { ...item, read: true, readAt: now })),
        )
      }
      window.dispatchEvent(new Event('resolvex:notifications-updated'))
    } catch (requestError) {
      console.error('Failed to mark all notifications as read:', requestError)
      setError('Unable to mark all notifications as read.')
    } finally {
      setMarkingAll(false)
    }
  }

  const unreadCount = notifications.filter((item) => !item.read).length

  return (
    <div className="mx-auto max-w-4xl space-y-6">
      <header className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Notification Center
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            Updates for your incidents, assignments, status changes, and comments.
          </p>
        </div>

        <div className="flex flex-wrap gap-2">
          <button
            type="button"
            onClick={() => void handleRefresh()}
            disabled={loading}
            className="inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
          >
            <RefreshCw size={15} />
            Refresh
          </button>
          <button
            type="button"
            onClick={() => void handleMarkAllRead()}
            disabled={loading || markingAll || unreadCount === 0}
            className="inline-flex items-center gap-2 rounded-lg bg-[#142b4a] px-3.5 py-2 text-sm font-medium text-white hover:bg-[#1d3b60] disabled:opacity-50"
          >
            <CheckCheck size={15} />
            {markingAll ? 'Updating...' : 'Mark all read'}
          </button>
        </div>
      </header>

      <div className="flex gap-2">
        <button
          type="button"
          onClick={() => handleFilterChange(false)}
          className={`rounded-md px-3.5 py-1.5 text-sm font-medium ${
            !unreadOnly
              ? 'bg-slate-900 text-white'
              : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
          }`}
        >
          All
        </button>
        <button
          type="button"
          onClick={() => handleFilterChange(true)}
          className={`rounded-md px-3.5 py-1.5 text-sm font-medium ${
            unreadOnly
              ? 'bg-slate-900 text-white'
              : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
          }`}
        >
          Unread
        </button>
      </div>

      {error && (
        <p role="alert" className="rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">
          {error}
        </p>
      )}

      <section className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        {loading ? (
          <p className="p-8 text-center text-sm text-slate-500">Loading notifications...</p>
        ) : notifications.length === 0 ? (
          <div className="flex flex-col items-center gap-2 p-10 text-center">
            <Bell className="text-slate-300" size={28} />
            <p className="text-sm font-medium text-slate-700">
              {unreadOnly ? 'No unread notifications.' : 'You are all caught up.'}
            </p>
            <p className="text-xs text-slate-500">
              New incident updates will appear here automatically.
            </p>
          </div>
        ) : (
          <ul className="divide-y divide-slate-100">
            {notifications.map((notification) => (
              <li
                key={notification.id}
                className={`flex flex-col justify-between gap-3 p-5 sm:flex-row sm:items-start ${
                  notification.read ? 'bg-white' : 'bg-teal-50/50'
                }`}
              >
                <div className="min-w-0 space-y-1">
                  <div className="flex flex-wrap items-center gap-2">
                    {!notification.read && (
                      <span className="h-2 w-2 rounded-full bg-teal-600" aria-label="Unread" />
                    )}
                    <p className="text-sm font-semibold text-slate-900">
                      {notification.title}
                    </p>
                    <span className="rounded-full bg-slate-100 px-2 py-0.5 text-[11px] font-medium text-slate-600">
                      {notification.type.replaceAll('_', ' ')}
                    </span>
                  </div>
                  <p className="text-sm text-slate-600">{notification.message}</p>
                  <div className="flex flex-wrap items-center gap-3 pt-1 text-xs text-slate-500">
                    <span>{formatTimestamp(notification.createdAt)}</span>
                    {notification.incidentId !== null && (
                      <Link
                        to={`/incidents/${notification.incidentId}`}
                        className="font-medium text-teal-700 hover:underline"
                      >
                        View INC-{notification.incidentId}
                      </Link>
                    )}
                  </div>
                </div>

                {!notification.read && (
                  <button
                    type="button"
                    onClick={() => void handleMarkRead(notification.id)}
                    disabled={updatingId === notification.id}
                    className="shrink-0 rounded-md border border-slate-300 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
                  >
                    {updatingId === notification.id ? 'Saving...' : 'Mark read'}
                  </button>
                )}
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  )
}

export default NotificationsPage
