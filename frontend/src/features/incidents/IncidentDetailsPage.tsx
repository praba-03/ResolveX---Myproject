
import { useEffect, useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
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
}

const nextStatus: Record<string, string> = {
  ASSIGNED: 'IN_PROGRESS',
  IN_PROGRESS: 'RESOLVED',
  RESOLVED: 'CLOSED',
}

function IncidentDetailsPage() {
  const { id } = useParams()
  const navigate = useNavigate()

  const [incident, setIncident] = useState<Incident | null>(null)
  const [technicians, setTechnicians] = useState<Technician[]>([])
  const [selectedTechnicianId, setSelectedTechnicianId] = useState('')

  const [loading, setLoading] = useState(true)
  const [techniciansLoading, setTechniciansLoading] = useState(true)
  const [error, setError] = useState('')
  const [technicianError, setTechnicianError] = useState('')
  const [editing, setEditing] = useState(false)
  const [saving, setSaving] = useState(false)
  const [deleting, setDeleting] = useState(false)
  const [statusUpdating, setStatusUpdating] = useState(false)
  const [assigning, setAssigning] = useState(false)
  const [saveError, setSaveError] = useState('')
  const [selectedStatus, setSelectedStatus] = useState('')

  const [formData, setFormData] = useState({
    title: '',
    description: '',
    priority: '',
    category: '',
  })

  useEffect(() => {
    const fetchIncident = async () => {
      try {
        const response = await api.get<Incident>(`/incidents/${id}`)
        setIncident(response.data)
        setSelectedStatus(nextStatus[response.data.status] || '')
        setSelectedTechnicianId(
          response.data.technician?.id.toString() || '',
        )

        setFormData({
          title: response.data.title,
          description: response.data.description,
          priority: response.data.priority,
          category: response.data.category,
        })
      } catch (err) {
        console.error('Failed to fetch incident:', err)
        setError('Incident not found or unable to load details.')
      } finally {
        setLoading(false)
      }
    }

    fetchIncident()
  }, [id])

  useEffect(() => {
    const fetchTechnicians = async () => {
      try {
        const response = await api.get<Technician[]>('/technicians')
        setTechnicians(response.data)
      } catch (err) {
        console.error('Failed to fetch technicians:', err)
        setTechnicianError('Unable to load available technicians.')
      } finally {
        setTechniciansLoading(false)
      }
    }

    fetchTechnicians()
  }, [])

  const handleSave = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()

    if (!incident) return

    setSaving(true)
    setSaveError('')

    try {
      const response = await api.put<Incident>(
        `/incidents/${incident.id}`,
        formData,
      )

      setIncident(response.data)
      setEditing(false)
    } catch (err) {
      console.error('Failed to update incident:', err)
      setSaveError('Unable to update incident. Please try again.')
    } finally {
      setSaving(false)
    }
  }

  const handleAssignTechnician = async () => {
    if (!incident || !selectedTechnicianId || assigning) return

    setAssigning(true)
    setSaveError('')

    try {
      const response = await api.patch<Incident>(
        `/incidents/${incident.id}/assign`,
        {
          technicianId: Number(selectedTechnicianId),
        },
      )

      setIncident(response.data)
      setSelectedStatus(nextStatus[response.data.status] || '')
    } catch (err) {
      console.error('Failed to assign technician:', err)
      setSaveError('Unable to assign technician. Please try again.')
    } finally {
      setAssigning(false)
    }
  }

  const handleStatusUpdate = async () => {
    if (!incident || !selectedStatus || statusUpdating) return

    setStatusUpdating(true)
    setSaveError('')

    try {
      const response = await api.patch<Incident>(
        `/incidents/${incident.id}/status`,
        { status: selectedStatus },
      )

      setIncident(response.data)
      setSelectedStatus(nextStatus[response.data.status] || '')
    } catch (err) {
      console.error('Failed to update incident status:', err)
      setSaveError('Unable to update status. Please try again.')
    } finally {
      setStatusUpdating(false)
    }
  }

  const handleDelete = async () => {
    if (!incident || deleting) return

    const confirmed = window.confirm(
      `Are you sure you want to delete Incident #${incident.id}? This action cannot be undone.`,
    )

    if (!confirmed) return

    setDeleting(true)
    setSaveError('')

    try {
      await api.delete(`/incidents/${incident.id}`)
      navigate('/incidents', { replace: true })
    } catch (err) {
      console.error('Failed to delete incident:', err)
      setSaveError('Unable to delete incident. Please try again.')
      setDeleting(false)
    }
  }

  if (loading) {
    return <p className="py-10 text-center text-slate-500">Loading incident details...</p>
  }

  if (error || !incident) {
    return (
      <div className="space-y-4">
        <p className="text-red-600">{error || 'Incident not found.'}</p>
        <Link to="/incidents" className="text-sm font-medium text-[#142b4a] hover:underline">
          ← Back to Incidents
        </Link>
      </div>
    )
  }

  const canAssign =
    incident.status === 'OPEN' || incident.status === 'ASSIGNED'

  return (
    <div className="mx-auto max-w-3xl space-y-8">
      <div>
        <Link
          to="/incidents"
          className="text-sm font-medium text-slate-500 hover:text-slate-900"
        >
          ← Back to Incidents
        </Link>

        <div className="mt-4 flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
          <div>
            <p className="text-sm font-medium text-slate-500">
              Incident #{incident.id}
            </p>
            <h1 className="mt-2 text-2xl font-bold tracking-tight text-slate-900">
              {incident.title}
            </h1>
          </div>

          {!editing && (
            <div className="flex flex-wrap gap-3">
              <button
                onClick={() => {
                  setSaveError('')
                  setEditing(true)
                }}
                className="rounded-md bg-[#142b4a] px-5 py-2.5 text-sm font-medium text-white transition hover:bg-[#1d3b60]"
              >
                Edit Incident
              </button>

              <button
                onClick={handleDelete}
                disabled={deleting}
                className="rounded-md border border-red-300 px-5 py-2.5 text-sm font-medium text-red-600 transition hover:bg-red-50 disabled:opacity-50"
              >
                {deleting ? 'Deleting...' : 'Delete Incident'}
              </button>
            </div>
          )}
        </div>
      </div>

      {saveError && (
        <p role="alert" className="text-sm text-red-600">{saveError}</p>
      )}

      {editing ? (
        <form onSubmit={handleSave} className="space-y-5 rounded-lg border border-slate-200 bg-white p-6">
          <h2 className="text-lg font-semibold text-slate-900">
            Edit Incident Details
          </h2>

          <div>
            <label className="mb-2 block text-sm font-medium text-slate-700">
              Title
            </label>
            <input
              required
              value={formData.title}
              onChange={(event) => setFormData({ ...formData, title: event.target.value })}
              className="w-full rounded-md border border-slate-300 px-3 py-2 text-sm outline-none focus:border-[#142b4a]"
            />
          </div>

          <div>
            <label className="mb-2 block text-sm font-medium text-slate-700">
              Description
            </label>
            <textarea
              required
              rows={5}
              value={formData.description}
              onChange={(event) => setFormData({ ...formData, description: event.target.value })}
              className="w-full rounded-md border border-slate-300 px-3 py-2 text-sm outline-none focus:border-[#142b4a]"
            />
          </div>

          <div className="grid grid-cols-1 gap-5 sm:grid-cols-2">
            <div>
              <label className="mb-2 block text-sm font-medium text-slate-700">
                Priority
              </label>
              <select
                value={formData.priority}
                onChange={(event) => setFormData({ ...formData, priority: event.target.value })}
                className="w-full rounded-md border border-slate-300 px-3 py-2 text-sm outline-none focus:border-[#142b4a]"
              >
                <option value="LOW">Low</option>
                <option value="MEDIUM">Medium</option>
                <option value="HIGH">High</option>
                <option value="CRITICAL">Critical</option>
              </select>
            </div>

            <div>
              <label className="mb-2 block text-sm font-medium text-slate-700">
                Category
              </label>
              <select
                value={formData.category}
                onChange={(event) => setFormData({ ...formData, category: event.target.value })}
                className="w-full rounded-md border border-slate-300 px-3 py-2 text-sm outline-none focus:border-[#142b4a]"
              >
                <option value="HARDWARE">Hardware</option>
                <option value="SOFTWARE">Software</option>
                <option value="NETWORK">Network</option>
                <option value="OTHER">Other</option>
              </select>
            </div>
          </div>

          <div className="flex flex-wrap gap-3">
            <button
              type="submit"
              disabled={saving}
              className="rounded-md bg-[#142b4a] px-5 py-2.5 text-sm font-medium text-white hover:bg-[#1d3b60] disabled:opacity-50"
            >
              {saving ? 'Saving...' : 'Save Changes'}
            </button>

            <button
              type="button"
              onClick={() => {
                setFormData({
                  title: incident.title,
                  description: incident.description,
                  priority: incident.priority,
                  category: incident.category,
                })
                setEditing(false)
                setSaveError('')
              }}
              className="rounded-md border border-slate-300 px-5 py-2.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Cancel
            </button>
          </div>
        </form>
      ) : (
        <section className="space-y-6 rounded-lg border border-slate-200 bg-white p-6">
          <div className="grid grid-cols-1 gap-6 sm:grid-cols-2">
            <div>
              <p className="text-xs font-medium uppercase tracking-wide text-slate-500">Status</p>
              <p className="mt-2 font-semibold text-slate-900">{incident.status}</p>
            </div>

            <div>
              <p className="text-xs font-medium uppercase tracking-wide text-slate-500">Priority</p>
              <p className="mt-2 font-semibold text-slate-900">{incident.priority}</p>
            </div>

            <div>
              <p className="text-xs font-medium uppercase tracking-wide text-slate-500">Category</p>
              <p className="mt-2 font-semibold text-slate-900">{incident.category}</p>
            </div>

            <div>
              <p className="text-xs font-medium uppercase tracking-wide text-slate-500">Incident ID</p>
              <p className="mt-2 font-semibold text-slate-900">#{incident.id}</p>
            </div>
          </div>

          <div className="border-t border-slate-200 pt-5">
            <p className="mb-3 text-xs font-medium uppercase tracking-wide text-slate-500">
              Technician Assignment
            </p>

            {incident.technician && (
              <div className="mb-4 rounded-md bg-slate-50 p-4">
                <p className="font-semibold text-slate-900">
                  {incident.technician.name}
                </p>
                <p className="mt-1 text-sm text-slate-600">
                  {incident.technician.email}
                </p>
                <p className="mt-1 text-sm text-slate-600">
                  Specialization: {incident.technician.specialization}
                </p>
              </div>
            )}

            {canAssign ? (
              <div className="space-y-3">
                <label className="block text-sm font-medium text-slate-700">
                  {incident.technician ? 'Reassign Technician' : 'Select Technician'}
                </label>

                {techniciansLoading ? (
                  <p className="text-sm text-slate-500">Loading technicians...</p>
                ) : technicianError ? (
                  <p className="text-sm text-red-600">{technicianError}</p>
                ) : technicians.length === 0 ? (
                  <p className="text-sm text-slate-500">
                    No available technicians found.
                  </p>
                ) : (
                  <div className="flex flex-col gap-3 sm:flex-row">
                    <select
                      value={selectedTechnicianId}
                      onChange={(event) => setSelectedTechnicianId(event.target.value)}
                      disabled={assigning}
                      className="w-full rounded-md border border-slate-300 px-3 py-2.5 text-sm outline-none focus:border-[#142b4a]"
                    >
                      <option value="">Choose a technician</option>
                      {technicians.map((technician) => (
                        <option key={technician.id} value={technician.id}>
                          {technician.name} - {technician.specialization}
                        </option>
                      ))}
                    </select>

                    <button
                      type="button"
                      onClick={handleAssignTechnician}
                      disabled={!selectedTechnicianId || assigning}
                      className="rounded-md bg-[#142b4a] px-5 py-2.5 text-sm font-medium text-white transition hover:bg-[#1d3b60] disabled:opacity-50"
                    >
                      {assigning ? 'Assigning...' : 'Assign Technician'}
                    </button>
                  </div>
                )}
              </div>
            ) : (
              <p className="text-sm text-slate-500">
                Technician assignment is locked for this incident status.
              </p>
            )}
          </div>

          <div className="border-t border-slate-200 pt-5">
            <p className="mb-3 text-xs font-medium uppercase tracking-wide text-slate-500">
              Update Incident Status
            </p>

            {selectedStatus ? (
              <div className="flex flex-col gap-3 sm:flex-row">
                <select
                  value={selectedStatus}
                  onChange={(event) => setSelectedStatus(event.target.value)}
                  disabled={statusUpdating}
                  className="w-full rounded-md border border-slate-300 px-3 py-2.5 text-sm outline-none focus:border-[#142b4a]"
                >
                  <option value={selectedStatus}>
                    {selectedStatus.replace('_', ' ')}
                  </option>
                </select>

                <button
                  type="button"
                  onClick={handleStatusUpdate}
                  disabled={statusUpdating}
                  className="rounded-md bg-[#142b4a] px-5 py-2.5 text-sm font-medium text-white transition hover:bg-[#1d3b60] disabled:opacity-50"
                >
                  {statusUpdating ? 'Updating...' : 'Update Status'}
                </button>
              </div>
            ) : (
              <p className="text-sm text-slate-500">
                This incident has completed its status workflow.
              </p>
            )}
          </div>

          <div className="border-t border-slate-200 pt-5">
            <p className="text-xs font-medium uppercase tracking-wide text-slate-500">Description</p>
            <p className="mt-3 whitespace-pre-wrap text-sm leading-6 text-slate-700">
              {incident.description}
            </p>
          </div>
        </section>
      )}
    </div>
  )
}

export default IncidentDetailsPage
