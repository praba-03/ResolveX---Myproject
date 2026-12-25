import { useEffect, useState } from 'react'
import api from '../../services/api'

interface Priority {
  code: string
  name: string
  rank: number
}

const tone: Record<string, string> = {
  LOW: 'bg-slate-100 text-slate-700',
  MEDIUM: 'bg-blue-50 text-blue-700',
  HIGH: 'bg-orange-50 text-orange-700',
  CRITICAL: 'bg-red-50 text-red-700',
}

function PriorityManagementPage() {
  const [priorities, setPriorities] = useState<Priority[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const loadPriorities = async () => {
    setLoading(true)
    setError('')
    try {
      const response = await api.get<Priority[]>('/priorities')
      setPriorities(response.data)
    } catch (requestError) {
      console.error('Failed to load priorities:', requestError)
      setError('Unable to load priorities.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    let active = true
    api.get<Priority[]>('/priorities')
      .then((response) => {
        if (active) setPriorities(response.data)
      })
      .catch((requestError: unknown) => {
        if (active) {
          console.error('Failed to load priorities:', requestError)
          setError('Unable to load priorities.')
        }
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [])

  return (
    <div className="space-y-6">
      <header className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Priority Management</h1>
          <p className="mt-1 text-sm text-slate-500">
            Approved incident priority values used across ResolveX.
          </p>
        </div>
        <button
          type="button"
          onClick={() => void loadPriorities()}
          disabled={loading}
          className="rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-medium text-slate-700 shadow-sm hover:bg-slate-50 disabled:opacity-50"
        >
          {loading ? 'Refreshing...' : 'Refresh'}
        </button>
      </header>

      {error && (
        <p role="alert" className="rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">
          {error}
        </p>
      )}

      <section className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-sm">
        <div className="grid grid-cols-[72px_1fr_80px] border-b border-slate-200 bg-slate-50 px-5 py-3 text-xs font-semibold uppercase tracking-wide text-slate-500">
          <span>Rank</span>
          <span>Priority</span>
          <span>Code</span>
        </div>
        {loading ? (
          <p className="p-8 text-center text-sm text-slate-500">Loading priorities...</p>
        ) : (
          <div className="divide-y divide-slate-100">
            {priorities.map((priority) => (
              <div key={priority.code} className="grid grid-cols-[72px_1fr_80px] items-center px-5 py-4">
                <span className="text-sm font-semibold text-slate-500">{priority.rank}</span>
                <span className={`w-fit rounded-full px-3 py-1 text-sm font-semibold ${tone[priority.code] || 'bg-slate-100 text-slate-700'}`}>
                  {priority.name}
                </span>
                <span className="text-sm font-medium text-slate-600">{priority.code}</span>
              </div>
            ))}
          </div>
        )}
      </section>
    </div>
  )
}

export default PriorityManagementPage
