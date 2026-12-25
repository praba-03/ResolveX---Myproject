import { Link } from 'react-router-dom'
import heroArtwork from '../../assets/resolvex-teal-hero.png'

function HeroSection() {
  return (
    <section id="workspace" className="overflow-hidden bg-[#F7F8FA]">
      <div className="mx-auto grid min-h-[620px] max-w-[1440px] items-center gap-10 px-4 py-14 sm:px-6 lg:grid-cols-[45%_55%] lg:px-8 lg:py-20">
        <div className="max-w-xl">
          <p className="text-xs font-bold uppercase tracking-[0.18em] text-teal-700">
            IT service management
          </p>
          <h1 className="mt-5 text-5xl font-bold leading-[0.98] tracking-[-0.035em] text-[#0F172A] sm:text-6xl lg:text-[64px]">
            Every incident.
            <span className="block text-teal-700">Under control.</span>
          </h1>
          <p className="mt-7 max-w-lg text-lg leading-8 text-slate-600">
            ResolveX connects incident reporting, technician assignment and resolution in one role-aware service management workspace.
          </p>
          <div className="mt-8 flex flex-wrap items-center gap-3">
            <Link
              to="/login"
              className="inline-flex h-12 items-center rounded-md bg-[#0F172A] px-5 text-sm font-semibold text-white hover:bg-slate-800 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-teal-700"
            >
              Sign in
            </Link>
            <a
              href="#workflow"
              className="inline-flex h-12 items-center rounded-md border border-slate-300 bg-white px-5 text-sm font-semibold text-[#0F172A] hover:border-teal-700 hover:text-teal-800 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-teal-700"
            >
              Explore workflow
            </a>
          </div>
        </div>

        <div className="flex min-w-0 items-center justify-center lg:justify-end">
          <img
            src={heroArtwork}
            alt="ResolveX infrastructure control core connecting IT monitoring, cloud, database and security services"
            className="h-auto w-full max-w-[760px] object-contain"
          />
        </div>
      </div>
    </section>
  )
}

export default HeroSection
