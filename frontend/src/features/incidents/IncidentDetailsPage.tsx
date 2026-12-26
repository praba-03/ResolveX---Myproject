
import { useEffect, useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import axios from 'axios'
import { History, Lock, MessageSquare } from 'lucide-react'
import api from '../../services/api'
import { getAuthenticatedRole } from '../../services/auth'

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

interface IncidentCommentItem {
  id: number
  incidentId: number
  authorId: number
  authorName: string
  authorRole: string
  body: string
  internal: boolean
  createdAt: string
  updatedAt: string | null
}

interface IncidentActivityItem {
  id: number
  incidentId: number
  actorId: number | null
  actorName: string
  actorRole: string | null
  activityType: string
  message: string
  metadataJson: string | null
  createdAt: string
}

const nextStatus: Record<string, string> = {
  ASSIGNED: 'IN_PROGRESS',
  IN_PROGRESS: 'RESOLVED',
  RESOLVED: 'CLOSED',
}

function formatDateTime(value: string) {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return date.toLocaleString()
}

function IncidentDetailsPage() {
  const { id } = useParams()
  const navigate = useNavigate()
  const role = getAuthenticatedRole()
  const isAdmin = role === 'ADMIN'
  const canManageIncident = role === 'ADMIN' || role === 'USER'
  const canUpdateStatus = role === 'ADMIN' || role === 'TECHNICIAN'
  const canAddInternalNote = role === 'ADMIN' || role === 'TECHNICIAN'

  const [incident, setIncident] = useState<Incident | null>(null)
  const [technicians, setTechnicians] = useState<Technician[]>([])
  const [selectedTechnicianId, setSelectedTechnicianId] = useState('')
  const [comments, setComments] = useState<IncidentCommentItem[]>([])
  const [activity, setActivity] = useState<IncidentActivityItem[]>([])
  const [commentBody, setCommentBody] = useState('')
  const [isInternalNote, setIsInternalNote] = useState(false)
  const [commentError, setCommentError] = useState('')
  const [commentSubmitting, setCommentSubmitting] = useState(false)
  const [timelineLoading, setTimelineLoading] = useState(true)

  const [loading, setLoading] = useState(true)
  const [techniciansLoading, setTechniciansLoading] = useState(isAdmin)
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
    if (!isAdmin) return
    let active = true

    api.get<Technician[]>('/technicians')
      .then((response) => {
        if (active) setTechnicians(response.data)
      })
      .catch((err: unknown) => {
        if (active) {
          console.error('Failed to fetch technicians:', err)
          setTechnicianError('Unable to load available technicians.')
        }
      })
      .finally(() => {
        if (active) setTechniciansLoading(false)
      })

    return () => {
      active = false
    }
  }, [isAdmin])

  useEffect(() => {
    if (!id) return
    let active = true
    Promise.all([
      api.get<IncidentCommentItem[]>(`/incidents/${id}/comments`),
      api.get<IncidentActivityItem[]>(`/incidents/${id}/activity`),
    ])
      .then(([commentsResponse, activityResponse]) => {
        if (active) {
          setComments(commentsResponse.data)
          setActivity(activityResponse.data)
        }
      })
      .catch((err: unknown) => {
        if (active) {
          console.error('Failed to load comments/activity:', err)
        }
      })
      .finally(() => {
        if (active) setTimelineLoading(false)
      })
    return () => {
      active = false
    }
  }, [id])

  const refreshTimeline = async (incidentId: number) => {
    try {
      const [commentsResponse, activityResponse] = await Promise.all([
        api.get<IncidentCommentItem[]>(`/incidents/${incidentId}/comments`),
        api.get<IncidentActivityItem[]>(`/incidents/${incidentId}/activity`),
      ])
      setComments(commentsResponse.data)
      setActivity(activityResponse.data)
    } catch (err) {
      console.error('Failed to refresh comments/activity:', err)
    }
  }

  const handleAddComment = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!incident || !commentBody.trim() || commentSubmitting) return

    setCommentSubmitting(true)
    setCommentError('')
    try {
      await api.post<IncidentCommentItem>(`/incidents/${incident.id}/comments`, {
        body: commentBody.trim(),
        internal: canAddInternalNote ? isInternalNote : false,
      })
      setCommentBody('')
      setIsInternalNote(false)
      await refreshTimeline(incident.id)
      window.dispatchEvent(new Event('resolvex:notifications-updated'))
    } catch (err) {
      console.error('Failed to post comment:', err)
      if (axios.isAxiosError(err) && err.response?.data?.message) {
        setCommentError(String(err.response.data.message))
      } else {
        setCommentError('Unable to post comment. Please try again.')
      }
    } finally {
      setCommentSubmitting(false)
    }
  }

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
      await refreshTimeline(incident.id)
      window.dispatchEvent(new Event('resolvex:notifications-updated'))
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
      await refreshTimeline(incident.id)
      window.dispatchEvent(new Event('resolvex:notifications-updated'))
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
      await refreshTimeline(incident.id)
      window.dispatchEvent(new Event('resolvex:notifications-updated'))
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
      if (axios.isAxiosError(err) && err.response?.status === 409 && err.response.data?.message) {
        setSaveError(String(err.response.data.message))
      } else {
        setSaveError('Unable to delete incident. Please try again.')
      }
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

          {!editing && canManageIncident && (
            <div className="flex shrink-0 flex-wrap gap-3">
              <button
                onClick={() => {
                  setSaveError('')
                  setEditing(true)
                }}
                className="whitespace-nowrap rounded-md bg-[#142b4a] px-5 py-2.5 text-sm font-medium text-white transition hover:bg-[#1d3b60]"
              >
                Edit Incident
              </button>

              <button
                onClick={handleDelete}
                disabled={deleting}
                className="whitespace-nowrap rounded-md border border-red-300 px-5 py-2.5 text-sm font-medium text-red-600 transition hover:bg-red-50 disabled:opacity-50"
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

      {editing && canManageIncident ? (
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

            {isAdmin ? (
              canAssign ? (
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
              )
            ) : !incident.technician ? (
              <p className="text-sm text-slate-500">
                No technician assigned yet.
              </p>
            ) : null}
          </div>

          {canUpdateStatus && (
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
                    className="shrink-0 whitespace-nowrap rounded-md bg-[#142b4a] px-5 py-2.5 text-sm font-medium text-white transition hover:bg-[#1d3b60] disabled:opacity-50"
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
          )}

          <div className="border-t border-slate-200 pt-5">
            <p className="text-xs font-medium uppercase tracking-wide text-slate-500">Description</p>
            <p className="mt-3 whitespace-pre-wrap text-sm leading-6 text-slate-700">
              {incident.description}
            </p>
          </div>
        </section>
      )}

      <section className="space-y-5 rounded-lg border border-slate-200 bg-white p-6">
        <div className="flex items-center gap-2">
          <MessageSquare size={18} className="text-slate-600" />
          <h2 className="text-lg font-semibold text-slate-900">
            Comments ({comments.length})
          </h2>
        </div>

        {timelineLoading ? (
          <p className="text-sm text-slate-500">Loading comments...</p>
        ) : comments.length === 0 ? (
          <p className="text-sm text-slate-500">No comments yet.</p>
        ) : (
          <ul className="space-y-3">
            {comments.map((comment) => (
              <li
                key={comment.id}
                className={`rounded-lg border p-4 ${
                  comment.internal
                    ? 'border-amber-200 bg-amber-50/70'
                    : 'border-slate-200 bg-slate-50/60'
                }`}
              >
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="text-sm font-semibold text-slate-900">
                      {comment.authorName}
                    </span>
                    <span className="rounded-full bg-slate-200 px-2 py-0.5 text-[11px] font-medium text-slate-700">
                      {comment.authorRole}
                    </span>
                    {comment.internal && (
                      <span className="inline-flex items-center gap-1 rounded-full bg-amber-200 px-2 py-0.5 text-[11px] font-semibold text-amber-900">
                        <Lock size={11} />
                        Internal note
                      </span>
                    )}
                  </div>
                  <span className="text-xs text-slate-500">
                    {formatDateTime(comment.createdAt)}
                  </span>
                </div>
                <p className="mt-2 whitespace-pre-wrap text-sm leading-6 text-slate-700">
                  {comment.body}
                </p>
              </li>
            ))}
          </ul>
        )}

        <form onSubmit={handleAddComment} className="space-y-3 border-t border-slate-200 pt-4">
          <label htmlFor="comment-body" className="block text-sm font-medium text-slate-700">
            Add a comment
          </label>
          <textarea
            id="comment-body"
            rows={3}
            maxLength={4000}
            required
            value={commentBody}
            onChange={(event) => setCommentBody(event.target.value)}
            placeholder="Share an update or question..."
            className="w-full rounded-md border border-slate-300 px-3 py-2 text-sm outline-none focus:border-[#142b4a]"
          />

          {canAddInternalNote && (
            <label className="flex items-center gap-2 text-sm text-slate-700">
              <input
                type="checkbox"
                checked={isInternalNote}
                onChange={(event) => setIsInternalNote(event.target.checked)}
                className="rounded border-slate-300"
              />
              <span>Internal note (visible to administrators and assigned technicians only)</span>
            </label>
          )}

          {commentError && (
            <p role="alert" className="text-sm text-red-600">{commentError}</p>
          )}

          <div className="flex justify-end">
            <button
              type="submit"
              disabled={commentSubmitting || !commentBody.trim()}
              className="rounded-md bg-[#142b4a] px-4 py-2 text-sm font-medium text-white hover:bg-[#1d3b60] disabled:opacity-50"
            >
              {commentSubmitting ? 'Posting...' : isInternalNote ? 'Add Internal Note' : 'Post Comment'}
            </button>
          </div>
        </form>
      </section>

      <section className="space-y-5 rounded-lg border border-slate-200 bg-white p-6">
        <div className="flex items-center gap-2">
          <History size={18} className="text-slate-600" />
          <h2 className="text-lg font-semibold text-slate-900">
            Activity Timeline ({activity.length})
          </h2>
        </div>

        {timelineLoading ? (
          <p className="text-sm text-slate-500">Loading activity timeline...</p>
        ) : activity.length === 0 ? (
          <p className="text-sm text-slate-500">No activity recorded yet.</p>
        ) : (
          <ol className="space-y-4 border-l-2 border-slate-200 pl-5">
            {activity.map((entry) => (
              <li key={entry.id} className="relative">
                <span
                  className={`absolute -left-[27px] top-1.5 h-3 w-3 rounded-full border-2 border-white ${
                    entry.activityType === 'INTERNAL_COMMENT_ADDED'
                      ? 'bg-amber-500'
                      : 'bg-teal-600'
                  }`}
                />
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="text-sm font-medium text-slate-900">{entry.message}</span>
                    <span className="rounded-full bg-slate-100 px-2 py-0.5 text-[11px] font-medium text-slate-600">
                      {entry.activityType.replaceAll('_', ' ')}
                    </span>
                  </div>
                  <span className="text-xs text-slate-500">
                    {formatDateTime(entry.createdAt)}
                  </span>
                </div>
                <p className="mt-0.5 text-xs text-slate-500">
                  By {entry.actorName}{entry.actorRole ? ` (${entry.actorRole})` : ''}
                </p>
              </li>
            ))}
          </ol>
        )}
      </section>
    </div>
  )
}

export default IncidentDetailsPage
