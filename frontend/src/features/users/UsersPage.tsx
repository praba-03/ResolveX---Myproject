
import { useCallback, useEffect, useMemo, useState } from 'react'
import axios from 'axios'
import api from '../../services/api'
import { getAuthenticatedEmail } from '../../services/auth'

type UserRole = 'ADMIN' | 'USER' | 'TECHNICIAN'

interface User {
  id: number
  name: string
  email: string
  role: UserRole
  enabled: boolean
  createdAt: string
}

interface ApiErrorResponse {
  message?: unknown
}

function UsersPage() {
  const [users, setUsers] = useState<User[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [roleFilter, setRoleFilter] = useState('ALL')
  const [updatingId, setUpdatingId] = useState<number | null>(null)
  const [actionMessage, setActionMessage] = useState('')
  const [actionError, setActionError] = useState('')

  const currentEmail = (getAuthenticatedEmail() || '').toLowerCase()

  const loadUsers = useCallback(async () => {
    const response = await api.get<User[]>('/users')
    return response.data
  }, [])

  const fetchUsers = useCallback(async () => {
    try {
      setLoading(true)
      setError('')
      setUsers(await loadUsers())
    } catch (err) {
      console.error('Failed to fetch users:', err)
      setError('Unable to load users. Please try again.')
    } finally {
      setLoading(false)
    }
  }, [loadUsers])

  useEffect(() => {
    let active = true

    void loadUsers()
      .then((loadedUsers) => {
        if (active) setUsers(loadedUsers)
      })
      .catch((err: unknown) => {
        if (active) {
          console.error('Failed to fetch users:', err)
          setError('Unable to load users. Please try again.')
        }
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [loadUsers])

  const filteredUsers = useMemo(() => {
    return users.filter((user) => {
      const searchTerm = search.toLowerCase()

      const matchesSearch =
        user.name?.toLowerCase().includes(searchTerm) ||
        user.email?.toLowerCase().includes(searchTerm)

      const matchesRole =
        roleFilter === 'ALL' || user.role === roleFilter

      return matchesSearch && matchesRole
    })
  }, [users, search, roleFilter])

  const handleStatusChange = async (user: User) => {
    const newStatus = !user.enabled

    if (
      !newStatus &&
      !window.confirm(
        `Are you sure you want to disable ${user.name} (${user.email})?`
      )
    ) {
      return
    }

    try {
      setUpdatingId(user.id)
      setActionMessage('')
      setActionError('')

      const response = await api.patch<User>(
        `/users/${user.id}/status`,
        { enabled: newStatus }
      )

      setUsers((previousUsers) =>
        previousUsers.map((item) =>
          item.id === user.id ? response.data : item
        )
      )

      setActionMessage(
        `${user.name} has been ${newStatus ? 'enabled' : 'disabled'} successfully.`
      )
    } catch (err: unknown) {
      console.error('Failed to update user status:', err)

      const responseMessage =
        axios.isAxiosError<ApiErrorResponse>(err) &&
        typeof err.response?.data?.message === 'string'
          ? err.response.data.message
          : ''

      setActionError(responseMessage || 'Unable to update account status. Please try again.')
    } finally {
      setUpdatingId(null)
    }
  }

  const formatDate = (date: string) => {
    if (!date) return '—'

    const parsedDate = new Date(date)

    if (Number.isNaN(parsedDate.getTime())) return '—'

    return parsedDate.toLocaleDateString('en-IN', {
      day: '2-digit',
      month: 'short',
      year: 'numeric',
    })
  }

  const roleStyles: Record<UserRole, string> = {
    ADMIN: 'bg-purple-100 text-purple-700',
    USER: 'bg-blue-100 text-blue-700',
    TECHNICIAN: 'bg-amber-100 text-amber-700',
  }

  const totalAdmins = users.filter((user) => user.role === 'ADMIN').length
  const totalTechnicians = users.filter(
    (user) => user.role === 'TECHNICIAN',
  ).length
  const activeUsers = users.filter((user) => user.enabled).length

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            User Management
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            View and monitor all registered ResolveX users.
          </p>
        </div>

        <button
          onClick={() => void fetchUsers()}
          disabled={loading}
          className="rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-medium text-slate-700 shadow-sm transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-50"
        >
          {loading ? 'Refreshing...' : 'Refresh'}
        </button>
      </div>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {[
          { label: 'Total Users', value: users.length, color: 'text-slate-900' },
          { label: 'Administrators', value: totalAdmins, color: 'text-purple-700' },
          { label: 'Technicians', value: totalTechnicians, color: 'text-amber-700' },
          { label: 'Active Accounts', value: activeUsers, color: 'text-emerald-700' },
        ].map((item) => (
          <div
            key={item.label}
            className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm"
          >
            <p className="text-sm font-medium text-slate-500">{item.label}</p>
            <p className={`mt-2 text-3xl font-bold ${item.color}`}>
              {item.value}
            </p>
          </div>
        ))}
      </div>

      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        <div className="flex flex-col gap-3 border-b border-slate-200 p-5 md:flex-row md:items-center md:justify-between">
          <div>
            <h2 className="text-lg font-semibold text-slate-900">
              Registered Users
            </h2>
            <p className="mt-1 text-sm text-slate-500">
              {filteredUsers.length} of {users.length} users
            </p>
          </div>

          <div className="flex flex-col gap-3 sm:flex-row">
            <input
              type="search"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              placeholder="Search name or email..."
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none transition focus:border-blue-500 focus:ring-2 focus:ring-blue-100 sm:w-64"
            />

            <select
              value={roleFilter}
              onChange={(event) => setRoleFilter(event.target.value)}
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm outline-none focus:border-blue-500"
            >
              <option value="ALL">All Roles</option>
              <option value="ADMIN">Admin</option>
              <option value="USER">User</option>
              <option value="TECHNICIAN">Technician</option>
            </select>
          </div>
        </div>

        {actionMessage && (
          <div className="border-b border-emerald-100 bg-emerald-50 px-5 py-3 text-sm text-emerald-700">
            {actionMessage}
          </div>
        )}

        {actionError && (
          <div className="border-b border-red-100 bg-red-50 px-5 py-3 text-sm text-red-700">
            {actionError}
          </div>
        )}

        {loading ? (
          <div className="p-12 text-center text-sm text-slate-500">
            Loading users...
          </div>
        ) : error ? (
          <div className="p-10 text-center">
            <p className="text-sm font-medium text-red-600">{error}</p>
            <button
              onClick={() => void fetchUsers()}
              className="mt-4 rounded-lg bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-700"
            >
              Try Again
            </button>
          </div>
        ) : filteredUsers.length === 0 ? (
          <div className="p-12 text-center text-sm text-slate-500">
            {users.length === 0
              ? 'No registered users found.'
              : 'No users match your search.'}
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full min-w-[900px] text-left text-sm">
              <thead className="bg-slate-50 text-xs uppercase tracking-wider text-slate-500">
                <tr>
                  <th className="px-5 py-4 font-semibold">User</th>
                  <th className="px-5 py-4 font-semibold">Role</th>
                  <th className="px-5 py-4 font-semibold">Status</th>
                  <th className="px-5 py-4 font-semibold">Created Date</th>
                  <th className="px-5 py-4 font-semibold">Action</th>
                </tr>
              </thead>

              <tbody className="divide-y divide-slate-100">
                {filteredUsers.map((user) => {
                  const isCurrentUser =
                    currentEmail !== '' &&
                    user.email.toLowerCase() === currentEmail

                  const isUpdating = updatingId === user.id

                  return (
                    <tr
                      key={user.id}
                      className="transition hover:bg-slate-50"
                    >
                      <td className="px-5 py-4">
                        <p className="font-semibold text-slate-800">
                          {user.name || 'Unnamed User'}
                        </p>
                        <p className="mt-1 text-xs text-slate-500">
                          {user.email}
                        </p>
                        {isCurrentUser && (
                          <span className="mt-1 inline-block text-xs font-medium text-blue-600">
                            Your account
                          </span>
                        )}
                      </td>

                      <td className="px-5 py-4">
                        <span
                          className={`inline-flex rounded-full px-3 py-1 text-xs font-semibold ${roleStyles[user.role] || 'bg-slate-100 text-slate-700'}`}
                        >
                          {user.role}
                        </span>
                      </td>

                      <td className="px-5 py-4">
                        <span
                          className={`inline-flex items-center gap-2 text-xs font-medium ${
                            user.enabled
                              ? 'text-emerald-700'
                              : 'text-red-600'
                          }`}
                        >
                          <span
                            className={`h-2 w-2 rounded-full ${
                              user.enabled ? 'bg-emerald-500' : 'bg-red-500'
                            }`}
                          />
                          {user.enabled ? 'Active' : 'Disabled'}
                        </span>
                      </td>

                      <td className="px-5 py-4 text-slate-600">
                        {formatDate(user.createdAt)}
                      </td>

                      <td className="px-5 py-4">
                        {isCurrentUser ? (
                          <span className="text-xs text-slate-400">
                            Current account
                          </span>
                        ) : (
                          <button
                            onClick={() => void handleStatusChange(user)}
                            disabled={isUpdating || (user.role === 'ADMIN' && !user.enabled)}
                            className={`rounded-lg px-3 py-2 text-xs font-semibold transition disabled:cursor-not-allowed disabled:opacity-50 ${
                              user.enabled
                                ? 'border border-red-200 bg-white text-red-600 hover:bg-red-50'
                                : 'bg-emerald-600 text-white hover:bg-emerald-700'
                            }`}
                          >
                            {isUpdating
                              ? 'Updating...'
                              : user.enabled
                                ? 'Disable'
                                : 'Enable'}
                          </button>
                        )}
                      </td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  )
}

export default UsersPage
