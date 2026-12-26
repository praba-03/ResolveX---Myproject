
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import api from '../../services/api'
import { getAuthenticatedRole } from '../../services/auth'

interface Incident {
  id: number
  title: string
  description: string
  status: string
  priority: string
  category: string
}

const statusStyles: Record<string, string> = {
  OPEN: 'bg-blue-50 text-blue-700 ring-blue-200',
  ASSIGNED: 'bg-purple-50 text-purple-700 ring-purple-200',
  IN_PROGRESS: 'bg-amber-50 text-amber-700 ring-amber-200',
  RESOLVED: 'bg-emerald-50 text-emerald-700 ring-emerald-200',
  CLOSED: 'bg-slate-100 text-slate-600 ring-slate-200',
}

const priorityStyles: Record<string, string> = {
  LOW: 'bg-slate-100 text-slate-600 ring-slate-200',
  MEDIUM: 'bg-blue-50 text-blue-700 ring-blue-200',
  HIGH: 'bg-orange-50 text-orange-700 ring-orange-200',
  CRITICAL: 'bg-red-50 text-red-700 ring-red-200',
}

function StatusBadge({ status }: { status: string }) {
  return (
    <span
      className={`inline-flex items-center rounded-full px-2.5 py-1 text-xs font-semibold ring-1 ring-inset ${
        statusStyles[status] || 'bg-slate-100 text-slate-600 ring-slate-200'
      }`}
    >
      {status.replaceAll('_', ' ')}
    </span>
  )
}

function PriorityBadge({ priority }: { priority: string }) {
  return (
    <span
      className={`inline-flex items-center rounded-full px-2.5 py-1 text-xs font-semibold ring-1 ring-inset ${
        priorityStyles[priority] || 'bg-slate-100 text-slate-600 ring-slate-200'
      }`}
    >
      {priority}
    </span>
  )
}

function IncidentListPage() {
  const role = getAuthenticatedRole()
  const canCreateIncident = role === 'ADMIN' || role === 'USER'

  const [incidents, setIncidents] = useState<Incident[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')

  useEffect(() => {
    const fetchIncidents = async () => {
      try {
        const response = await api.get<Incident[]>('/incidents')
        setIncidents(response.data)
      } catch (err) {
        console.error('Failed to fetch incidents:', err)
        setError('Unable to load incidents. Please try again.')
      } finally {
        setLoading(false)
      }
    }

    fetchIncidents()
  }, [])

  const filteredIncidents = incidents.filter((incident) =>
    `${incident.id} ${incident.title} ${incident.priority} ${incident.status} ${incident.category}`
      .toLowerCase()
      .includes(search.toLowerCase()),
  )

  return (
    <div className="space-y-8">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Incidents
          </h1>
          <p className="mt-2 text-sm text-slate-500">
            Monitor, track and manage IT service incidents.
          </p>
        </div>

        {canCreateIncident && (
          <Link
            to="/incidents/new"
            className="rounded-md bg-[#142b4a] px-5 py-2.5 text-sm font-medium text-white transition hover:bg-[#1d3b60]"
          >
            + Create Incident
          </Link>
        )}
      </div>

      <section className="overflow-hidden rounded-lg border border-slate-200 bg-white">
        <div className="flex flex-col gap-3 border-b border-slate-200 p-5 sm:flex-row sm:items-center sm:justify-between">
          <h2 className="font-semibold text-slate-900">
            All Incidents ({incidents.length})
          </h2>

          <input
            type="search"
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Search incidents..."
            className="w-full rounded-md border border-slate-300 px-3 py-2 text-sm outline-none transition focus:border-[#142b4a] sm:w-64"
          />
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-6 py-4 font-medium">Incident ID</th>
                <th className="px-6 py-4 font-medium">Title</th>
                <th className="px-6 py-4 font-medium">Priority</th>
                <th className="px-6 py-4 font-medium">Status</th>
                <th className="px-6 py-4 font-medium">Category</th>
                <th className="px-6 py-4 font-medium">Created</th>
              </tr>
            </thead>

            <tbody>
              {loading ? (
                <tr>
                  <td colSpan={6} className="px-6 py-14 text-center text-slate-500">
                    Loading incidents...
                  </td>
                </tr>
              ) : error ? (
                <tr>
                  <td colSpan={6} className="px-6 py-14 text-center text-red-600">
                    {error}
                  </td>
                </tr>
              ) : filteredIncidents.length === 0 ? (
                <tr>
                  <td colSpan={6} className="px-6 py-14 text-center">
                    <p className="font-medium text-slate-700">
                      {search ? 'No matching incidents found' : 'No incidents found'}
                    </p>
                    <p className="mt-1 text-sm text-slate-500">
                      {search
                        ? 'Try a different search.'
                        : 'Create an incident to see it listed here.'}
                    </p>
                  </td>
                </tr>
              ) : (
                filteredIncidents.map((incident) => (
                  <tr
                    key={incident.id}
                    className="border-t border-slate-100 hover:bg-slate-50"
                  >
                    <td className="px-6 py-4 font-medium text-slate-700">
                      #{incident.id}
                    </td>

                    <td className="px-6 py-4 text-slate-900">
                      <Link
                        to={`/incidents/${incident.id}`}
                        className="font-medium text-[#142b4a] hover:underline"
                      >
                        {incident.title}
                      </Link>
                    </td>

                    <td className="px-6 py-4">
                      <PriorityBadge priority={incident.priority} />
                    </td>

                    <td className="px-6 py-4">
                      <StatusBadge status={incident.status} />
                    </td>

                    <td className="px-6 py-4 text-slate-600">
                      {incident.category}
                    </td>

                    <td className="px-6 py-4 text-slate-500">
                      —
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  )
}

export default IncidentListPage
