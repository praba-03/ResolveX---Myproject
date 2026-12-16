
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import api from '../../services/api'

interface Technician {
  id: number
  name: string
  email: string
  specialization: string
  available: boolean
}

interface Incident {
  id: number
  title: string
  description: string
  status: string
  priority: string
  category: string
  technician: Technician | null
  updatedAt: string | null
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

function formatDate(date: string | null) {
  if (!date) return 'Not available'

  const parsedDate = new Date(date)

  if (Number.isNaN(parsedDate.getTime())) return 'Not available'

  return parsedDate.toLocaleString('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    hour12: true,
  })
}

function DashboardPage() {
  const [incidents, setIncidents] = useState<Incident[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    const fetchIncidents = async () => {
      try {
        const response = await api.get<Incident[]>('/incidents')
        setIncidents(response.data)
      } catch (err) {
        console.error('Failed to fetch dashboard incidents:', err)
        setError('Unable to load dashboard data. Please try again.')
      } finally {
        setLoading(false)
      }
    }

    fetchIncidents()
  }, [])

  const metrics = [
    {
      label: 'Total Incidents',
      value: incidents.length,
      note: 'All reported incidents',
    },
    {
      label: 'Open Incidents',
      value: incidents.filter((incident) => incident.status === 'OPEN').length,
      note: 'Awaiting assignment',
    },
    {
      label: 'In Progress',
      value: incidents.filter((incident) => incident.status === 'IN_PROGRESS').length,
      note: 'Currently being handled',
    },
    {
      label: 'Resolved',
      value: incidents.filter(
        (incident) => ['RESOLVED', 'CLOSED'].includes(incident.status),
      ).length,
      note: 'Resolved and closed incidents',
    },
    {
      label: 'Critical Incidents',
      value: incidents.filter((incident) => incident.priority === 'CRITICAL').length,
      note: 'All critical-priority incidents',
    },
  ]

  const recentIncidents = [...incidents]
    .sort((a, b) => b.id - a.id)
    .slice(0, 5)

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-slate-900">
          Dashboard
        </h1>
        <p className="mt-2 text-sm text-slate-500">
          Overview of your IT service management activity.
        </p>
      </div>

      {error && (
        <p
          role="alert"
          className="rounded-md border border-red-200 bg-red-50 p-4 text-sm text-red-700"
        >
          {error}
        </p>
      )}

      <section className="grid grid-cols-1 gap-5 sm:grid-cols-2 xl:grid-cols-5">
        {metrics.map((metric) => (
          <article
            key={metric.label}
            className={`rounded-lg border bg-white p-5 ${
              metric.label === 'Critical Incidents'
                ? 'border-red-200'
                : 'border-slate-200'
            }`}
          >
            <p className="text-sm font-medium text-slate-500">
              {metric.label}
            </p>
            <p
              className={`mt-4 text-3xl font-semibold ${
                metric.label === 'Critical Incidents'
                  ? 'text-red-600'
                  : 'text-slate-900'
              }`}
            >
              {loading ? '—' : metric.value}
            </p>
            <p className="mt-2 text-xs text-slate-500">{metric.note}</p>
          </article>
        ))}
      </section>

      <section className="overflow-hidden rounded-lg border border-slate-200 bg-white">
        <div className="flex flex-col justify-between gap-2 border-b border-slate-200 px-6 py-5 sm:flex-row sm:items-center">
          <div>
            <h2 className="text-base font-semibold text-slate-900">
              Recent Incidents
            </h2>
            <p className="mt-1 text-sm text-slate-500">
              Latest reported incidents, ordered by incident ID.
            </p>
          </div>

          <Link
            to="/incidents"
            className="text-sm font-medium text-[#142b4a] hover:underline"
          >
            View All Incidents →
          </Link>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-6 py-4 font-medium">Incident</th>
                <th className="px-6 py-4 font-medium">Priority</th>
                <th className="px-6 py-4 font-medium">Status</th>
                <th className="px-6 py-4 font-medium">Assigned To</th>
                <th className="px-6 py-4 font-medium">Last Updated</th>
              </tr>
            </thead>

            <tbody>
              {loading ? (
                <tr>
                  <td colSpan={5} className="px-6 py-12 text-center text-slate-500">
                    Loading incidents...
                  </td>
                </tr>
              ) : error ? (
                <tr>
                  <td colSpan={5} className="px-6 py-12 text-center text-slate-500">
                    Dashboard data is unavailable.
                  </td>
                </tr>
              ) : recentIncidents.length === 0 ? (
                <tr>
                  <td colSpan={5} className="px-6 py-12 text-center">
                    <p className="font-medium text-slate-700">
                      No incidents available
                    </p>
                    <p className="mt-1 text-sm text-slate-500">
                      Incident records will appear here once they are created.
                    </p>
                  </td>
                </tr>
              ) : (
                recentIncidents.map((incident) => (
                  <tr
                    key={incident.id}
                    className="border-t border-slate-100 hover:bg-slate-50"
                  >
                    <td className="px-6 py-4">
                      <Link
                        to={`/incidents/${incident.id}`}
                        className="font-medium text-[#142b4a] hover:underline"
                      >
                        {incident.title}
                      </Link>
                      <p className="mt-1 text-xs text-slate-500">
                        #{incident.id}
                      </p>
                    </td>

                    <td className="px-6 py-4">
                      <span
                        className={`inline-flex rounded-full px-2.5 py-1 text-xs font-semibold ring-1 ring-inset ${
                          priorityStyles[incident.priority] ||
                          'bg-slate-100 text-slate-600 ring-slate-200'
                        }`}
                      >
                        {incident.priority}
                      </span>
                    </td>

                    <td className="px-6 py-4">
                      <span
                        className={`inline-flex rounded-full px-2.5 py-1 text-xs font-semibold ring-1 ring-inset ${
                          statusStyles[incident.status] ||
                          'bg-slate-100 text-slate-600 ring-slate-200'
                        }`}
                      >
                        {incident.status.replaceAll('_', ' ')}
                      </span>
                    </td>

                    <td className="px-6 py-4 text-slate-700">
                      {incident.technician?.name || 'Unassigned'}
                    </td>

                    <td className="whitespace-nowrap px-6 py-4 text-xs text-slate-500">
                      {formatDate(incident.updatedAt)}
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

export default DashboardPage
