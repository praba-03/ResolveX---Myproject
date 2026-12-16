import { Link } from 'react-router-dom'

function AccessDeniedPage() {
  return (
    <main className="flex min-h-screen items-center justify-center bg-[#f5f7fa] px-4">
      <section className="w-full max-w-lg rounded-xl border border-slate-200 bg-white p-8 text-center shadow-sm">
        <h1 className="text-2xl font-semibold text-slate-900">
          Access denied
        </h1>
        <p className="mt-3 text-sm text-slate-500">
          Your account does not have permission to view this page.
        </p>
        <Link
          to="/dashboard"
          className="mt-6 inline-flex rounded-md bg-[#142b4a] px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-[#1b3a61]"
        >
          Return to dashboard
        </Link>
      </section>
    </main>
  )
}

export default AccessDeniedPage
