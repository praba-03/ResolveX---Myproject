import { useCallback, useEffect, useMemo, useState } from 'react'
import { Activity, CheckCircle2, Clock3, Layers3 } from 'lucide-react'
import api from '../../services/api'

interface Incident {
  id: number
  title: string
  status: string
  priority: string
  category: string
  updatedAt: string | null
  technician: { id: number; name: string } | null
}

const statusCategories = [
  { value: 'OPEN', label: 'Open', color: 'bg-blue-500' },
  { value: 'ASSIGNED', label: 'Assigned', color: 'bg-violet-500' },
  { value: 'IN_PROGRESS', label: 'In progress', color: 'bg-amber-500' },
  { value: 'RESOLVED', label: 'Resolved', color: 'bg-emerald-500' },
  { value: 'CLOSED', label: 'Closed', color: 'bg-slate-400' },
]

const priorityCategories = [
  { value: 'CRITICAL', label: 'Critical', color: 'bg-red-500' },
  { value: 'HIGH', label: 'High', color: 'bg-orange-500' },
  { value: 'MEDIUM', label: 'Medium', color: 'bg-blue-500' },
  { value: 'LOW', label: 'Low', color: 'bg-slate-400' },
]

interface ChartCategory {
  value: string
  label: string
  color: string
}

function includeObservedCategories(
  categories: ChartCategory[],
  values: string[],
  color: string,
) {
  const knownValues = new Set(categories.map(({ value }) => value))
  const additionalValues = Array.from(new Set(
    values.filter((value) => value && !knownValues.has(value)),
  )).sort()

  return [
    ...categories,
    ...additionalValues.map((value) => ({
      value,
      label: value.replaceAll('_', ' '),
      color,
    })),
  ]
}

function ReportsPage() {
  const [incidents, setIncidents] = useState<Incident[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [priorityFilter, setPriorityFilter] = useState('')
  const [categoryFilter, setCategoryFilter] = useState('')
  const [technicianFilter, setTechnicianFilter] = useState('')
  const [updatedFrom, setUpdatedFrom] = useState('')
  const [updatedTo, setUpdatedTo] = useState('')

  const loadReportData = useCallback(async () => {
    const response = await api.get<Incident[]>('/reports/advanced', {
      params: {
        status: statusFilter || undefined,
        priority: priorityFilter || undefined,
        category: categoryFilter || undefined,
        technicianId: technicianFilter || undefined,
        updatedFrom: updatedFrom || undefined,
        updatedTo: updatedTo || undefined,
      },
    })
    return response.data
  }, [statusFilter, priorityFilter, categoryFilter, technicianFilter, updatedFrom, updatedTo])

  useEffect(() => {
    let active = true
    void loadReportData()
      .then((reportIncidents) => {
        if (active) setIncidents(reportIncidents)
      })
      .catch((err: unknown) => {
        if (active) {
          console.error('Failed to fetch report data:', err)
          setError('Unable to load reports. Please try again.')
        }
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [loadReportData])

  const refreshReports = async () => {
    setLoading(true)
    setError('')
    try {
      setIncidents(await loadReportData())
    } catch (err) {
      console.error('Failed to fetch report data:', err)
      setError('Unable to load reports. Please try again.')
    } finally {
      setLoading(false)
    }
  }

  const exportCsv = () => {
    const header = ['Reference', 'Title', 'Priority', 'Status', 'Category', 'Technician', 'Last updated']
    const rows = incidents.map((incident) => [
      `INC-${incident.id}`,
      incident.title,
      incident.priority,
      incident.status,
      incident.category,
      incident.technician?.name || 'Unassigned',
      incident.updatedAt || '',
    ])
    const escape = (value: string | number) => `"${String(value).replaceAll('"', '""')}"`
    const csv = [header, ...rows].map((row) => row.map(escape).join(',')).join('\n')
    const url = URL.createObjectURL(new Blob([csv], { type: 'text/csv;charset=utf-8' }))
    const anchor = document.createElement('a')
    anchor.href = url
    anchor.download = 'resolvex-report.csv'
    anchor.click()
    URL.revokeObjectURL(url)
  }

  const technicians = useMemo(
    () => Array.from(
      new Map(
        incidents
          .filter((incident) => incident.technician)
          .map((incident) => [incident.technician!.id, incident.technician!]),
      ).values(),
    ),
    [incidents],
  )
  const categories = useMemo(
    () => Array.from(new Set(incidents.map((incident) => incident.category).filter(Boolean))).sort(),
    [incidents],
  )

  const observedStatuses = useMemo(
    () => includeObservedCategories(
      statusCategories,
      incidents.map((incident) => incident.status),
      'bg-fuchsia-500',
    ),
    [incidents],
  )
  const observedPriorities = useMemo(
    () => includeObservedCategories(
      priorityCategories,
      incidents.map((incident) => incident.priority),
      'bg-teal-500',
    ),
    [incidents],
  )

  const statusCounts = useMemo(
    () => Object.fromEntries(
      observedStatuses.map(({ value }) => [
        value,
        incidents.filter((incident) => incident.status === value).length,
      ]),
    ) as Record<string, number>,
    [incidents, observedStatuses],
  )
  const priorityCounts = useMemo(
    () => Object.fromEntries(
      observedPriorities.map(({ value }) => [
        value,
        incidents.filter((incident) => incident.priority === value).length,
      ]),
    ) as Record<string, number>,
    [incidents, observedPriorities],
  )
  const maximumStatusCount = Math.max(1, ...Object.values(statusCounts))
  const maximumPriorityCount = Math.max(1, ...Object.values(priorityCounts))

  const pendingCount = (statusCounts.OPEN || 0) + (statusCounts.ASSIGNED || 0)
  const inProgressCount = statusCounts.IN_PROGRESS || 0
  const resolvedCount = (statusCounts.RESOLVED || 0) + (statusCounts.CLOSED || 0)
  const summaries = [
    {
      label: 'Total incidents',
      value: incidents.length,
      description: 'Incidents in the system',
      icon: Layers3,
      tone: 'text-slate-900',
      iconTone: 'bg-slate-100 text-slate-600',
    },
    {
      label: 'Resolved',
      value: resolvedCount,
      description: 'Resolved or closed',
      icon: CheckCircle2,
      tone: 'text-emerald-700',
      iconTone: 'bg-emerald-50 text-emerald-700',
    },
    {
      label: 'Pending',
      value: pendingCount,
      description: 'Open or awaiting assignment',
      icon: Clock3,
      tone: 'text-amber-700',
      iconTone: 'bg-amber-50 text-amber-700',
    },
    {
      label: 'In progress',
      value: inProgressCount,
      description: 'Currently being worked on',
      icon: Activity,
      tone: 'text-blue-700',
      iconTone: 'bg-blue-50 text-blue-700',
    },
  ]

  return (
    <div className="space-y-7">
      <header className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Reports
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            Incident volume and distribution across status and priority.
          </p>
        </div>
        <div className="flex gap-3">
          <button
            type="button"
            onClick={exportCsv}
            disabled={loading || incidents.length === 0}
            className="rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-medium text-slate-700 shadow-sm hover:bg-slate-50 disabled:opacity-50"
          >
            Export CSV
          </button>
          <button
            type="button"
            onClick={() => void refreshReports()}
            disabled={loading}
            className="rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-medium text-slate-700 shadow-sm hover:bg-slate-50 disabled:opacity-50"
          >
            {loading ? 'Refreshing...' : 'Refresh'}
          </button>
        </div>
      </header>

      <section className="grid grid-cols-1 gap-3 rounded-xl border border-slate-200 bg-white p-4 shadow-sm md:grid-cols-3 xl:grid-cols-6">
        <label className="text-xs font-medium text-slate-600">
          Status
          <select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)} className="mt-1.5 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm">
            <option value="">All statuses</option>
            {statusCategories.map((status) => <option key={status.value} value={status.value}>{status.label}</option>)}
          </select>
        </label>
        <label className="text-xs font-medium text-slate-600">
          Priority
          <select value={priorityFilter} onChange={(event) => setPriorityFilter(event.target.value)} className="mt-1.5 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm">
            <option value="">All priorities</option>
            {priorityCategories.map((priority) => <option key={priority.value} value={priority.value}>{priority.label}</option>)}
          </select>
        </label>
        <label className="text-xs font-medium text-slate-600">
          Category
          <select value={categoryFilter} onChange={(event) => setCategoryFilter(event.target.value)} className="mt-1.5 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm">
            <option value="">All categories</option>
            {categories.map((category) => <option key={category} value={category}>{category}</option>)}
          </select>
        </label>
        <label className="text-xs font-medium text-slate-600">
          Technician
          <select value={technicianFilter} onChange={(event) => setTechnicianFilter(event.target.value)} className="mt-1.5 w-full rounded-md border border-slate-300 bg-white px-3 py-2 text-sm">
            <option value="">All technicians</option>
            {technicians.map((technician) => <option key={technician.id} value={technician.id}>{technician.name}</option>)}
          </select>
        </label>
        <label className="text-xs font-medium text-slate-600">
          Updated from
          <input type="datetime-local" value={updatedFrom} onChange={(event) => setUpdatedFrom(event.target.value)} className="mt-1.5 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" />
        </label>
        <label className="text-xs font-medium text-slate-600">
          Updated to
          <input type="datetime-local" value={updatedTo} onChange={(event) => setUpdatedTo(event.target.value)} className="mt-1.5 w-full rounded-md border border-slate-300 px-3 py-2 text-sm" />
        </label>
      </section>

      {error && (
        <div className="rounded-lg border border-red-200 bg-red-50 p-4">
          <p role="alert" className="text-sm text-red-700">{error}</p>
          <button
            type="button"
            onClick={() => void refreshReports()}
            className="mt-2 text-sm font-semibold text-red-800 underline"
          >
            Try again
          </button>
        </div>
      )}

      <section className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {summaries.map((summary) => {
          const Icon = summary.icon
          return (
            <article key={summary.label} className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
              <div className="flex items-start justify-between gap-3">
                <div>
                  <p className="text-sm font-medium text-slate-500">{summary.label}</p>
                  <p className={`mt-3 text-3xl font-bold ${summary.tone}`}>
                    {loading ? '—' : summary.value}
                  </p>
                </div>
                <span className={`rounded-lg p-2.5 ${summary.iconTone}`}>
                  <Icon size={20} />
                </span>
              </div>
              <p className="mt-2 text-xs text-slate-500">{summary.description}</p>
            </article>
          )
        })}
      </section>

      <div className="grid grid-cols-1 gap-5 xl:grid-cols-2">
        <ChartPanel
          title="Incidents by status"
          description="Distribution across the incident lifecycle."
          categories={observedStatuses}
          counts={statusCounts}
          maximum={maximumStatusCount}
          loading={loading}
        />
        <ChartPanel
          title="Incidents by priority"
          description="Distribution by reported severity."
          categories={observedPriorities}
          counts={priorityCounts}
          maximum={maximumPriorityCount}
          loading={loading}
        />
      </div>
    </div>
  )
}

function ChartPanel({
  title,
  description,
  categories,
  counts,
  maximum,
  loading,
}: {
  title: string
  description: string
  categories: ChartCategory[]
  counts: Record<string, number>
  maximum: number
  loading: boolean
}) {
  return (
    <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
      <div className="mb-6">
        <h2 className="font-semibold text-slate-900">{title}</h2>
        <p className="mt-1 text-sm text-slate-500">{description}</p>
      </div>
      <div className="space-y-5" role="img" aria-label={title}>
        {categories.map((category) => {
          const count = counts[category.value] || 0
          const width = loading ? 0 : count / maximum * 100
          return (
            <div key={category.value}>
              <div className="mb-2 flex items-center justify-between gap-3 text-sm">
                <span className="font-medium capitalize text-slate-700">{category.label}</span>
                <span className="tabular-nums text-slate-500">
                  {loading ? '—' : count}
                </span>
              </div>
              <div className="h-2.5 overflow-hidden rounded-full bg-slate-100">
                <div
                  className={`h-full rounded-full transition-all duration-500 ${category.color}`}
                  style={{ width: `${width}%` }}
                />
              </div>
            </div>
          )
        })}
      </div>
      {!loading && Object.values(counts).every((count) => count === 0) && (
        <p className="mt-5 text-center text-sm text-slate-500">
          No incident data to display yet.
        </p>
      )}
    </section>
  )
}

export default ReportsPage
