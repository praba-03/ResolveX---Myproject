import { useState } from 'react'
import { Link } from 'react-router-dom'
import HeroSection from '../components/welcome/HeroSection'
import { getStoredToken, hasValidStoredToken } from '../services/auth'

const workflow = [
  {
    step: '01',
    title: 'Report',
    text: 'Users create incidents with priority and category context.',
  },
  {
    step: '02',
    title: 'Assign',
    text: 'Administrators route work to the appropriate technician.',
  },
  {
    step: '03',
    title: 'Resolve',
    text: 'Technicians progress assigned incidents through controlled statuses.',
  },
]

function BrandMark() {
  return (
    <span className="grid h-8 w-8 place-items-center rounded-md bg-[#0F172A] text-xs font-bold tracking-tight text-white" aria-hidden="true">
      RX
    </span>
  )
}

function WelcomePage() {
  const [authenticated] = useState(
    () => Boolean(getStoredToken()) && hasValidStoredToken(),
  )
  const [mobileOpen, setMobileOpen] = useState(false)

  return (
    <main className="min-h-screen bg-[#F3F5F7] text-[#0F172A]">
      <header className="sticky top-0 z-50 border-b border-slate-200 bg-white">
        <div className="mx-auto flex h-16 max-w-[1440px] items-center px-4 sm:px-6 lg:px-8">
          <Link to="/" className="flex items-center gap-3" aria-label="ResolveX home">
            <BrandMark />
            <span className="text-lg font-bold tracking-tight">Resolve<span className="text-teal-700">X</span></span>
          </Link>

          <nav className="ml-12 hidden items-center gap-8 md:flex" aria-label="Primary navigation">
            <a href="#workspace" className="text-sm font-medium text-slate-600 hover:text-slate-950 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-teal-700">Workspace</a>
            <a href="#workflow" className="text-sm font-medium text-slate-600 hover:text-slate-950 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-teal-700">Workflow</a>
          </nav>

          <div className="ml-auto hidden md:block">
            <Link
              to={authenticated ? '/dashboard' : '/login'}
              className="inline-flex h-9 items-center rounded-md bg-[#0F172A] px-4 text-sm font-semibold text-white hover:bg-slate-800 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-teal-700"
            >
              {authenticated ? 'Open workspace' : 'Sign in'}
            </Link>
          </div>

          <button
            type="button"
            onClick={() => setMobileOpen((open) => !open)}
            className="ml-auto grid h-9 w-9 place-items-center rounded-md border border-slate-300 text-slate-700 md:hidden"
            aria-expanded={mobileOpen}
            aria-controls="mobile-navigation"
          >
            <span className="sr-only">Toggle navigation</span>
            <span aria-hidden="true">{mobileOpen ? '×' : '☰'}</span>
          </button>
        </div>
        {mobileOpen && (
          <nav id="mobile-navigation" className="border-t border-slate-200 bg-white px-4 py-3 md:hidden" aria-label="Mobile navigation">
            <div className="flex flex-col gap-1">
              <a href="#workspace" onClick={() => setMobileOpen(false)} className="rounded-md px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-100">Workspace</a>
              <a href="#workflow" onClick={() => setMobileOpen(false)} className="rounded-md px-3 py-2 text-sm font-medium text-slate-700 hover:bg-slate-100">Workflow</a>
              <Link to={authenticated ? '/dashboard' : '/login'} className="mt-2 rounded-md bg-[#0F172A] px-3 py-2 text-center text-sm font-semibold text-white">
                {authenticated ? 'Open workspace' : 'Sign in'}
              </Link>
            </div>
          </nav>
        )}
      </header>

      <HeroSection />

      <section id="workflow" className="border-t border-slate-200 bg-white">
        <div className="mx-auto max-w-[1440px] px-4 py-16 sm:px-6 lg:px-8 lg:py-20">
          <div className="grid gap-10 lg:grid-cols-[280px_1fr]">
            <div>
              <p className="text-xs font-bold uppercase tracking-[0.18em] text-teal-700">Resolution workflow</p>
              <h2 className="mt-3 text-2xl font-bold tracking-tight text-slate-950">One controlled operating path.</h2>
            </div>
            <div className="grid border-y border-slate-200 md:grid-cols-3">
              {workflow.map((item, index) => (
                <article key={item.step} className={`py-6 md:px-6 ${index > 0 ? 'border-t border-slate-200 md:border-l md:border-t-0' : ''}`}>
                  <div className="flex items-center gap-3">
                    <span className="grid h-8 w-8 place-items-center rounded-md border border-slate-300 text-xs font-bold text-slate-700">{item.step}</span>
                    <h3 className="text-base font-semibold text-slate-950">{item.title}</h3>
                  </div>
                  <p className="mt-4 text-sm leading-6 text-slate-600">{item.text}</p>
                </article>
              ))}
            </div>
          </div>
        </div>
      </section>
      <footer className="bg-[#0F172A] text-slate-300">
        <div className="mx-auto flex max-w-[1440px] flex-col gap-3 px-4 py-8 text-sm sm:flex-row sm:items-center sm:justify-between sm:px-6 lg:px-8">
          <p><span className="font-semibold text-white">ResolveX</span> · IT Service Management</p>
          <p className="text-slate-400">Created by Prabakaran S</p>
        </div>
      </footer>
    </main>
  )
}

export default WelcomePage
