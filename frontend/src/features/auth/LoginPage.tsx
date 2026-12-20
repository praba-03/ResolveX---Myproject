import { useState, type FormEvent } from 'react'
import { isAxiosError } from 'axios'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import api from '../../services/api'
import { storeToken } from '../../services/auth'

interface LoginResponse {
  token: string
}

interface ErrorResponse {
  message?: string
}

function LoginPage() {
  const navigate = useNavigate()
  const location = useLocation()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const registered = location.state?.registered === true

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')
    setSubmitting(true)

    try {
      const response = await api.post<LoginResponse>('/auth/login', {
        email,
        password,
      })
      storeToken(response.data.token)
      navigate('/dashboard', { replace: true })
    } catch (requestError) {
      if (isAxiosError<ErrorResponse>(requestError)) {
        setError(
          requestError.response?.data.message ||
            'Unable to sign in. Please check your credentials.',
        )
      } else {
        setError('Unable to sign in. Please try again.')
      }
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="flex min-h-screen items-center justify-center bg-[#f5f7fa] px-4 py-10">
      <section className="w-full max-w-md rounded-xl border border-slate-200 bg-white p-8 shadow-sm">
        <div className="mb-8">
          <p className="text-2xl font-bold tracking-tight text-[#142b4a]">
            Resolve<span className="text-teal-600">X</span>
          </p>
          <h1 className="mt-8 text-2xl font-semibold text-slate-900">
            Sign in to ResolveX
          </h1>
          <p className="mt-2 text-sm text-slate-500">
            Use your ResolveX account to manage IT service requests.
          </p>
        </div>

        {registered && (
          <p
            role="status"
            className="mb-5 rounded-md border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-700"
          >
            Account created successfully. Sign in to continue.
          </p>
        )}

        {error && (
          <p
            role="alert"
            className="mb-5 rounded-md border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
          >
            {error}
          </p>
        )}

        <form className="space-y-5" onSubmit={handleSubmit}>
          <label className="block">
            <span className="mb-2 block text-sm font-medium text-slate-700">
              Email address
            </span>
            <input
              type="email"
              required
              autoComplete="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              className="w-full rounded-md border border-slate-300 px-3 py-2.5 text-sm text-slate-900 outline-none transition focus:border-teal-600 focus:ring-2 focus:ring-teal-100"
            />
          </label>

          <label className="block">
            <span className="mb-2 block text-sm font-medium text-slate-700">
              Password
            </span>
            <input
              type="password"
              required
              autoComplete="current-password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              className="w-full rounded-md border border-slate-300 px-3 py-2.5 text-sm text-slate-900 outline-none transition focus:border-teal-600 focus:ring-2 focus:ring-teal-100"
            />
          </label>

          <button
            type="submit"
            disabled={submitting}
            className="w-full rounded-md bg-[#142b4a] px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-[#1b3a61] disabled:cursor-not-allowed disabled:opacity-60"
          >
            {submitting ? 'Signing in...' : 'Sign in'}
          </button>
        </form>

        <p className="mt-6 text-center text-sm text-slate-500">
          New to ResolveX?{' '}
          <Link
            to="/register"
            className="font-medium text-teal-700 hover:underline"
          >
            Create an account
          </Link>
        </p>
      </section>
    </main>
  )
}

export default LoginPage

