
import { Link } from 'react-router-dom'
import HeroSection from '../components/welcome/HeroSection'

const features = [
  {
    number: '01',
    title: 'Incident Management',
    description:
      'Create, track, prioritize, and resolve incidents through a centralized workflow.',
  },
  {
    number: '02',
    title: 'Technician Assignment',
    description:
      'Assign incidents to the right technicians and monitor their resolution progress.',
  },
  {
    number: '03',
    title: 'Team Coordination',
    description:
      'Manage technician availability, specializations, and active workloads efficiently.',
  },
  {
    number: '04',
    title: 'User Management',
    description:
      'Manage user accounts, access permissions, and account status from one place.',
  },
  {
    number: '05',
    title: 'Reports & Analytics',
    description:
      'Understand incident trends, priorities, and resolution performance with reports.',
  },
  {
    number: '06',
    title: 'Role-Based Access',
    description:
      'Provide appropriate access for administrators, technicians, and regular users.',
  },
]

function WelcomePage() {
  return (
    <main className="min-h-screen bg-[#F6F8FA]">

      {/* HEADER */}
      <header className="sticky top-0 z-50 border-b border-[#E2E8F0] bg-white/95 backdrop-blur-md">
        <div className="mx-auto flex h-20 max-w-7xl items-center justify-between px-6 sm:px-10 lg:px-12">

          <Link to="/" className="flex items-center gap-1">
            <span className="text-2xl font-bold tracking-tight text-[#0F172A]">
              Resolve
            </span>
            <span className="text-2xl font-bold tracking-tight text-[#0D9488]">
              X
            </span>
          </Link>

          <Link
            to="/login"
            className="inline-flex items-center justify-center rounded-lg bg-[#0F172A] px-6 py-2.5 text-sm font-semibold text-white shadow-sm transition-all duration-200 hover:-translate-y-0.5 hover:bg-[#1E293B] hover:shadow-md"
          >
            Login
            <span className="ml-2" aria-hidden="true">→</span>
          </Link>

        </div>
      </header>

      {/* HERO */}
      <HeroSection />

      {/* FEATURES */}
      <section
        id="features"
        className="scroll-mt-20 border-t border-[#D1D5DB]/70 bg-white px-6 py-24"
      >
        <div className="mx-auto max-w-7xl">

          <div className="mb-14 max-w-2xl">
            <p className="mb-3 text-sm font-semibold uppercase tracking-[0.2em] text-[#137A63]">
              What ResolveX offers
            </p>

            <h2 className="text-3xl font-bold tracking-tight text-[#10243E] sm:text-4xl">
              Everything you need to manage incidents.
            </h2>

            <p className="mt-4 text-base leading-7 text-[#5E6C7B]">
              A centralized platform designed to simplify incident
              management, improve collaboration, and keep your team organized.
            </p>
          </div>

          <div className="grid grid-cols-1 gap-x-8 gap-y-10 sm:grid-cols-2 lg:grid-cols-3">
            {features.map((feature) => (
              <article
                key={feature.number}
                className="group border-t border-[#D1D5DB] pt-6 transition-colors duration-300 hover:border-[#137A63]"
              >
                <span className="text-sm font-semibold tracking-wider text-[#137A63]">
                  {feature.number}
                </span>

                <h3 className="mt-5 text-xl font-semibold text-[#10243E]">
                  {feature.title}
                </h3>

                <p className="mt-3 text-sm leading-7 text-[#5E6C7B]">
                  {feature.description}
                </p>

                <div className="mt-6 h-px w-0 bg-[#137A63] transition-all duration-300 group-hover:w-full" />
              </article>
            ))}
          </div>
        </div>
      </section>

      {/* FOOTER */}
      <footer className="border-t border-[#D1D5DB]/70 bg-[#F6F8FA] px-6 py-7">
        <p className="text-center text-sm text-[#5E6C7B]">
          Created by{' '}
          <span className="font-semibold text-[#10243E]">
            Prabakaran S
          </span>
        </p>
      </footer>

    </main>
  )
}

export default WelcomePage
