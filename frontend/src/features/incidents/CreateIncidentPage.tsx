
import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import api from '../../services/api'

function CreateIncidentPage() {
  const navigate = useNavigate()
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setLoading(true)
    setError('')

    const formData = new FormData(event.currentTarget)

    const incident = {
      title: formData.get('title'),
      description: formData.get('description'),
      priority: formData.get('priority'),
      category: formData.get('category'),
    }

    try {
      await api.post('/incidents', incident)
      navigate('/incidents')
    } catch (err) {
      console.error('Incident creation failed:', err)
      setError('Unable to create incident. Please check the backend and try again.')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="mx-auto max-w-3xl space-y-8">
      <div>
        <Link
          to="/incidents"
          className="text-sm font-medium text-slate-500 hover:text-slate-900"
        >
          ← Back to Incidents
        </Link>

        <h1 className="mt-4 text-2xl font-bold tracking-tight text-slate-900">
          Create Incident
        </h1>

        <p className="mt-2 text-sm text-slate-500">
          Provide the details of the IT issue you are reporting.
        </p>
      </div>

      <form onSubmit={handleSubmit} className="space-y-6 rounded-lg border border-slate-200 bg-white p-6">
        <div className="space-y-2">
          <label htmlFor="title" className="text-sm font-medium text-slate-700">
            Incident Title
          </label>
          <input
            id="title"
            name="title"
            required
            placeholder="Briefly describe the issue"
            className="w-full rounded-md border border-slate-300 px-3 py-2.5 text-sm outline-none focus:border-[#142b4a]"
          />
        </div>

        <div className="space-y-2">
          <label htmlFor="description" className="text-sm font-medium text-slate-700">
            Description
          </label>
          <textarea
            id="description"
            name="description"
            required
            rows={5}
            placeholder="Explain the issue and its impact..."
            className="w-full resize-y rounded-md border border-slate-300 px-3 py-2.5 text-sm outline-none focus:border-[#142b4a]"
          />
        </div>

        <div className="grid grid-cols-1 gap-6 sm:grid-cols-2">
          <div className="space-y-2">
            <label htmlFor="priority" className="text-sm font-medium text-slate-700">
              Priority
            </label>
            <select
              id="priority"
              name="priority"
              required
              defaultValue="MEDIUM"
              className="w-full rounded-md border border-slate-300 bg-white px-3 py-2.5 text-sm outline-none focus:border-[#142b4a]"
            >
              <option value="LOW">Low</option>
              <option value="MEDIUM">Medium</option>
              <option value="HIGH">High</option>
              <option value="CRITICAL">Critical</option>
            </select>
          </div>

          <div className="space-y-2">
            <label htmlFor="category" className="text-sm font-medium text-slate-700">
              Category
            </label>
            <select
              id="category"
              name="category"
              defaultValue=""
              required
              className="w-full rounded-md border border-slate-300 bg-white px-3 py-2.5 text-sm outline-none focus:border-[#142b4a]"
            >
              <option value="" disabled>Select category</option>
              <option value="HARDWARE">Hardware</option>
              <option value="SOFTWARE">Software</option>
              <option value="NETWORK">Network</option>
              <option value="ACCESS">Access</option>
              <option value="OTHER">Other</option>
            </select>
          </div>
        </div>

        {error && (
          <p role="alert" className="text-sm text-red-600">
            {error}
          </p>
        )}

        <div className="flex justify-end gap-3 border-t border-slate-200 pt-5">
          <Link
            to="/incidents"
            className="rounded-md border border-slate-300 px-4 py-2.5 text-sm font-medium text-slate-700 hover:bg-slate-50"
          >
            Cancel
          </Link>

          <button
            type="submit"
            disabled={loading}
            className="rounded-md bg-[#142b4a] px-5 py-2.5 text-sm font-medium text-white hover:bg-[#1d3b60] disabled:cursor-not-allowed disabled:opacity-60"
          >
            {loading ? 'Submitting...' : 'Submit Incident'}
          </button>
        </div>
      </form>
    </div>
  )
}

export default CreateIncidentPage
