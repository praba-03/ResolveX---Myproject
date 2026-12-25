import { useCallback, useEffect, useMemo, useState, type FormEvent } from 'react'
import { Search, UserRoundPlus, UsersRound } from 'lucide-react'
import api from '../../services/api'

interface Technician {
  id: number
  name: string
  email: string
  specialization: string | null
  available: boolean
}

interface Incident {
  id: number
  status: string
  technician: { id: number } | null
}

interface TechnicianGroup {
  specialization: string
  technicians: Technician[]
}

function specializationLabel(value: string | null): string {
  const trimmed = value?.trim()
  if (!trimmed) return 'Unspecified'

  return trimmed
    .split(/\s+/)
    .map((word) => word.charAt(0).toUpperCase() + word.slice(1).toLowerCase())
    .join(' ')
}

function TeamsPage() {
  const [technicians, setTechnicians] = useState<Technician[]>([])
  const [incidents, setIncidents] = useState<Incident[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [availabilityFilter, setAvailabilityFilter] = useState('ALL')
  const [showCreateForm, setShowCreateForm] = useState(false)
  const [formData, setFormData] = useState({
    name: '',
    email: '',
    specialization: '',
  })
  const [saving, setSaving] = useState(false)
  const [updatingId, setUpdatingId] = useState<number | null>(null)
  const [actionMessage, setActionMessage] = useState('')
  const [actionError, setActionError] = useState('')
  const [accountTechnicianId, setAccountTechnicianId] = useState<number | null>(null)
  const [accountPassword, setAccountPassword] = useState('')
  const [creatingAccount, setCreatingAccount] = useState(false)

  const loadTeamData = useCallback(async () => {
    const [technicianResponse, incidentResponse] = await Promise.all([
      api.get<Technician[]>('/technicians/team'),
      api.get<Incident[]>('/incidents'),
    ])
    return [technicianResponse.data, incidentResponse.data] as const
  }, [])

  const fetchTeamData = useCallback(async () => {
    try {
      const [teamTechnicians, teamIncidents] = await loadTeamData()
      setTechnicians(teamTechnicians)
      setIncidents(teamIncidents)
    } catch (err) {
      console.error('Failed to fetch team data:', err)
      setError('Unable to load the technician roster. Please try again.')
    } finally {
      setLoading(false)
    }
  }, [loadTeamData])

  useEffect(() => {
    let active = true
    void loadTeamData()
      .then(([teamTechnicians, teamIncidents]) => {
        if (active) {
          setTechnicians(teamTechnicians)
          setIncidents(teamIncidents)
        }
      })
      .catch((err: unknown) => {
        if (active) {
          console.error('Failed to fetch team data:', err)
          setError('Unable to load the technician roster. Please try again.')
        }
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [loadTeamData])

  const groups = useMemo<TechnicianGroup[]>(() => {
    const filtered = technicians.filter((technician) => {
      const matchesSearch =
        `${technician.name} ${technician.email} ${technician.specialization || ''}`
          .toLowerCase()
          .includes(search.toLowerCase())
      const matchesAvailability =
        availabilityFilter === 'ALL' ||
        (availabilityFilter === 'AVAILABLE' && technician.available) ||
        (availabilityFilter === 'UNAVAILABLE' && !technician.available)
      return matchesSearch && matchesAvailability
    })

    const grouped = new Map<string, Technician[]>()
    filtered.forEach((technician) => {
      const specialization = technician.specialization?.trim() || ''
      const key = specialization.toLowerCase() || 'unspecified'
      const members = grouped.get(key) || []
      members.push(technician)
      grouped.set(key, members)
    })

    return Array.from(grouped, ([key, members]) => ({
      specialization: specializationLabel(
        members[0]?.specialization?.trim() || (key === 'unspecified' ? null : key),
      ),
      technicians: members.sort((a, b) => a.name.localeCompare(b.name)),
    })).sort((a, b) => a.specialization.localeCompare(b.specialization))
  }, [technicians, search, availabilityFilter])

  const availableCount = technicians.filter((technician) => technician.available).length
  const activeWorkCount = incidents.filter(
    (incident) =>
      incident.technician &&
      !['RESOLVED', 'CLOSED'].includes(incident.status),
  ).length

  const handleCreateTechnician = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (saving) return

    try {
      setSaving(true)
      setActionError('')
      setActionMessage('')
      await api.post<Technician>('/technicians', {
        name: formData.name.trim(),
        email: formData.email.trim(),
        specialization: formData.specialization.trim() || null,
      })
      setFormData({ name: '', email: '', specialization: '' })
      setShowCreateForm(false)
      setActionMessage('Technician added to the roster.')
      await fetchTeamData()
    } catch (err) {
      console.error('Failed to add technician:', err)
      setActionError('Unable to add technician. Check the email and try again.')
    } finally {
      setSaving(false)
    }
  }

  const handleAvailabilityChange = async (technician: Technician) => {
    try {
      setUpdatingId(technician.id)
      setActionError('')
      setActionMessage('')
      const response = await api.patch<Technician>(
        `/technicians/${technician.id}/availability`,
        { available: !technician.available },
      )
      setTechnicians((current) =>
        current.map((item) => item.id === technician.id ? response.data : item),
      )
      setActionMessage(
        `${technician.name} marked ${response.data.available ? 'available' : 'unavailable'}.`,
      )
    } catch (err) {
      console.error('Failed to update technician availability:', err)
      setActionError('Unable to update availability. Please try again.')
    } finally {
      setUpdatingId(null)
    }
  }

  const handleCreateAccount = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (accountTechnicianId === null || creatingAccount) return

    try {
      setCreatingAccount(true)
      setActionError('')
      setActionMessage('')
      await api.post(`/technicians/${accountTechnicianId}/account`, {
        password: accountPassword,
      })
      setActionMessage('Technician login account created.')
      setAccountTechnicianId(null)
      setAccountPassword('')
    } catch (err) {
      console.error('Failed to create technician account:', err)
      setActionError('Unable to create the technician login account. The email may already have an account.')
    } finally {
      setCreatingAccount(false)
    }
  }

  return (
    <div className="space-y-7">
      <header className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Teams
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            Manage the technician roster, availability, and active workload.
          </p>
        </div>
        <div className="flex flex-wrap gap-3">
          <button
            type="button"
            onClick={() => {
              setLoading(true)
              setError('')
              void fetchTeamData()
            }}
            disabled={loading}
            className="rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-medium text-slate-700 shadow-sm hover:bg-slate-50 disabled:opacity-50"
          >
            {loading ? 'Refreshing...' : 'Refresh'}
          </button>
          <button
            type="button"
            onClick={() => {
              setShowCreateForm((shown) => !shown)
              setActionError('')
              setActionMessage('')
            }}
            className="inline-flex items-center gap-2 rounded-lg bg-[#142b4a] px-4 py-2.5 text-sm font-medium text-white hover:bg-[#1d3b60]"
          >
            <UserRoundPlus size={17} />
            Add technician
          </button>
        </div>
      </header>

      <section className="grid grid-cols-1 gap-4 sm:grid-cols-3">
        {[
          { label: 'Technicians', value: technicians.length, color: 'text-slate-900' },
          { label: 'Available', value: availableCount, color: 'text-emerald-700' },
          { label: 'Active assigned incidents', value: activeWorkCount, color: 'text-blue-700' },
        ].map((item) => (
          <article key={item.label} className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
            <p className="text-sm font-medium text-slate-500">{item.label}</p>
            <p className={`mt-2 text-3xl font-bold ${item.color}`}>
              {loading ? '—' : item.value}
            </p>
          </article>
        ))}
      </section>

      {showCreateForm && (
        <form
          onSubmit={handleCreateTechnician}
          className="space-y-4 rounded-xl border border-slate-200 bg-white p-5 shadow-sm"
        >
          <div>
            <h2 className="font-semibold text-slate-900">Add a technician</h2>
            <p className="mt-1 text-sm text-slate-500">
              New technicians are added to the roster as available.
            </p>
          </div>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <label className="text-sm font-medium text-slate-700">
              Name
              <input
                required
                maxLength={120}
                value={formData.name}
                onChange={(event) => setFormData({ ...formData, name: event.target.value })}
                className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2.5 font-normal outline-none focus:border-blue-500"
              />
            </label>
            <label className="text-sm font-medium text-slate-700">
              Email
              <input
                required
                type="email"
                maxLength={254}
                value={formData.email}
                onChange={(event) => setFormData({ ...formData, email: event.target.value })}
                className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2.5 font-normal outline-none focus:border-blue-500"
              />
            </label>
            <label className="text-sm font-medium text-slate-700">
              Specialization
              <input
                maxLength={120}
                value={formData.specialization}
                onChange={(event) => setFormData({ ...formData, specialization: event.target.value })}
                placeholder="Optional"
                className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2.5 font-normal outline-none focus:border-blue-500"
              />
            </label>
          </div>
          <div className="flex flex-wrap gap-3">
            <button
              type="submit"
              disabled={saving}
              className="rounded-lg bg-[#142b4a] px-4 py-2.5 text-sm font-medium text-white hover:bg-[#1d3b60] disabled:opacity-50"
            >
              {saving ? 'Adding...' : 'Add technician'}
            </button>
            <button
              type="button"
              onClick={() => setShowCreateForm(false)}
              className="rounded-lg border border-slate-300 px-4 py-2.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Cancel
            </button>
          </div>
        </form>
      )}

      {actionMessage && (
        <p role="status" className="rounded-lg border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-700">
          {actionMessage}
        </p>
      )}
      {actionError && (
        <p role="alert" className="rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {actionError}
        </p>
      )}

      <section className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        <div className="flex flex-col gap-3 border-b border-slate-200 p-5 md:flex-row md:items-center md:justify-between">
          <div>
            <h2 className="flex items-center gap-2 text-lg font-semibold text-slate-900">
              <UsersRound size={19} className="text-teal-700" />
              Technician roster
            </h2>
            <p className="mt-1 text-sm text-slate-500">
              Organized by each technician&apos;s recorded specialization.
            </p>
          </div>
          <div className="flex flex-col gap-3 sm:flex-row">
            <label className="relative">
              <span className="sr-only">Search technicians</span>
              <Search size={16} className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
              <input
                type="search"
                value={search}
                onChange={(event) => setSearch(event.target.value)}
                placeholder="Search roster..."
                className="w-full rounded-lg border border-slate-300 py-2 pl-9 pr-3 text-sm outline-none focus:border-blue-500 sm:w-56"
              />
            </label>
            <select
              aria-label="Filter by availability"
              value={availabilityFilter}
              onChange={(event) => setAvailabilityFilter(event.target.value)}
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm outline-none focus:border-blue-500"
            >
              <option value="ALL">All availability</option>
              <option value="AVAILABLE">Available</option>
              <option value="UNAVAILABLE">Unavailable</option>
            </select>
          </div>
        </div>

        {loading ? (
          <p className="p-12 text-center text-sm text-slate-500">Loading technician roster...</p>
        ) : error ? (
          <div className="p-10 text-center">
            <p role="alert" className="text-sm text-red-600">{error}</p>
            <button
              type="button"
              onClick={() => {
                setLoading(true)
                setError('')
                void fetchTeamData()
              }}
              className="mt-4 rounded-lg bg-slate-900 px-4 py-2 text-sm font-medium text-white hover:bg-slate-700"
            >
              Try again
            </button>
          </div>
        ) : groups.length === 0 ? (
          <div className="p-12 text-center">
            <p className="font-medium text-slate-700">
              {technicians.length === 0 ? 'No technicians in the roster yet.' : 'No technicians match these filters.'}
            </p>
            <p className="mt-1 text-sm text-slate-500">
              {technicians.length === 0
                ? 'Add a technician to start building the roster.'
                : 'Try a different search or availability filter.'}
            </p>
          </div>
        ) : (
          <div className="divide-y divide-slate-100">
            {groups.map((group) => (
              <section key={group.specialization} className="p-5">
                <div className="mb-4 flex items-center justify-between gap-3">
                  <h3 className="font-semibold text-slate-800">{group.specialization}</h3>
                  <span className="text-xs text-slate-500">
                    {group.technicians.length} {group.technicians.length === 1 ? 'technician' : 'technicians'}
                  </span>
                </div>
                <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
                  {group.technicians.map((technician) => {
                    const assigned = incidents.filter(
                      (incident) => incident.technician?.id === technician.id,
                    )
                    const active = assigned.filter(
                      (incident) => !['RESOLVED', 'CLOSED'].includes(incident.status),
                    ).length

                    return (
                      <article key={technician.id} className="rounded-xl border border-slate-200 p-4 transition hover:border-slate-300">
                        <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-start">
                          <div className="min-w-0">
                            <div className="flex flex-wrap items-center gap-2">
                              <h4 className="font-semibold text-slate-900">{technician.name}</h4>
                              <span className={`rounded-full px-2.5 py-1 text-xs font-semibold ${
                                technician.available
                                  ? 'bg-emerald-50 text-emerald-700'
                                  : 'bg-slate-100 text-slate-600'
                              }`}>
                                {technician.available ? 'Available' : 'Unavailable'}
                              </span>
                            </div>
                            <p className="mt-1 break-all text-sm text-slate-500">{technician.email}</p>
                          </div>
                          <button
                            type="button"
                            onClick={() => void handleAvailabilityChange(technician)}
                            disabled={updatingId === technician.id}
                            className={`shrink-0 rounded-lg border px-3 py-2 text-xs font-semibold transition disabled:opacity-50 ${
                              technician.available
                                ? 'border-slate-300 text-slate-700 hover:bg-slate-50'
                                : 'border-emerald-200 text-emerald-700 hover:bg-emerald-50'
                            }`}
                          >
                            {updatingId === technician.id
                              ? 'Updating...'
                              : technician.available ? 'Mark unavailable' : 'Mark available'}
                          </button>
                        </div>
                        {accountTechnicianId === technician.id ? (
                          <form
                            onSubmit={handleCreateAccount}
                            className="mt-4 flex flex-col gap-3 rounded-lg border border-blue-100 bg-blue-50 p-3 sm:flex-row sm:items-end"
                          >
                            <label className="flex-1 text-sm font-medium text-slate-700">
                              Initial password
                              <input
                                required
                                type="password"
                                autoComplete="new-password"
                                value={accountPassword}
                                onChange={(event) => setAccountPassword(event.target.value)}
                                className="mt-1.5 w-full rounded-lg border border-slate-300 bg-white px-3 py-2 font-normal outline-none focus:border-blue-500"
                              />
                            </label>
                            <div className="flex gap-2">
                              <button
                                type="submit"
                                disabled={creatingAccount || !accountPassword}
                                className="rounded-lg bg-[#142b4a] px-3 py-2 text-xs font-semibold text-white disabled:opacity-50"
                              >
                                {creatingAccount ? 'Creating...' : 'Create account'}
                              </button>
                              <button
                                type="button"
                                onClick={() => {
                                  setAccountTechnicianId(null)
                                  setAccountPassword('')
                                }}
                                className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-xs font-semibold text-slate-700"
                              >
                                Cancel
                              </button>
                            </div>
                          </form>
                        ) : (
                          <button
                            type="button"
                            onClick={() => {
                              setAccountTechnicianId(technician.id)
                              setAccountPassword('')
                              setActionError('')
                              setActionMessage('')
                            }}
                            className="mt-4 rounded-lg border border-blue-200 px-3 py-2 text-xs font-semibold text-blue-700 hover:bg-blue-50"
                          >
                            Create Technician Account
                          </button>
                        )}
                        <div className="mt-4 flex flex-wrap gap-x-6 gap-y-2 border-t border-slate-100 pt-3 text-sm text-slate-600">
                          <span>{active} active {active === 1 ? 'incident' : 'incidents'}</span>
                          <span>{assigned.length} total assigned</span>
                        </div>
                      </article>
                    )
                  })}
                </div>
              </section>
            ))}
          </div>
        )}
      </section>
    </div>
  )
}

export default TeamsPage
