
import { useState } from 'react'
import type { PointerEvent } from 'react'
import { Link } from 'react-router-dom'

interface Tilt {
  x: number
  y: number
}

function HeroSection() {
  const [tilt, setTilt] = useState<Tilt>({ x: 0, y: 0 })

  const handlePointerMove = (event: PointerEvent<HTMLDivElement>) => {
    if (event.pointerType === 'touch') return

    const rect = event.currentTarget.getBoundingClientRect()
    const x = (event.clientX - rect.left) / rect.width
    const y = (event.clientY - rect.top) / rect.height

    setTilt({
      x: (0.5 - y) * 3,
      y: (x - 0.5) * 4,
    })
  }

  const resetTilt = () => setTilt({ x: 0, y: 0 })

  return (
    <section className="w-full overflow-x-clip bg-white">
      <div className="mx-auto grid min-h-[calc(100vh-80px)] max-w-7xl grid-cols-1 items-center gap-12 px-6 py-16 sm:px-10 lg:grid-cols-12 lg:gap-10 lg:px-12 lg:py-16">

        {/* LEFT SIDE */}
        <div className="min-w-0 lg:col-span-6">
          <div className="mb-6 flex items-center gap-3">
            <span className="h-[2px] w-8 bg-[#0D9488]" />
            <p className="text-xs font-bold tracking-[0.2em] text-[#0D9488]">
              WELCOME TO RESOLVEX
            </p>
          </div>

          <h1 className="text-5xl font-bold leading-[1.12] tracking-tight text-[#0F172A] sm:text-6xl xl:text-7xl">
            Every incident.
            <br />
            <span className="text-[#0D9488]">Under control.</span>
          </h1>

          <p className="mt-7 max-w-lg text-base leading-8 text-[#64748B] sm:text-lg">
            A smarter way to manage incidents, coordinate technicians and
            keep every issue moving towards resolution.
          </p>

          <div className="mt-9 flex flex-wrap items-center gap-4">
            <Link
              to="/login"
              className="inline-flex items-center gap-3 rounded-lg bg-[#0F172A] px-7 py-3.5 text-sm font-semibold text-white transition duration-200 hover:-translate-y-0.5 hover:bg-[#1E293B]"
            >
              Get Started <span aria-hidden="true">→</span>
            </Link>

            <a
              href="#features"
              className="inline-flex items-center gap-2 rounded-lg border border-[#D1D5DB] px-7 py-3.5 text-sm font-semibold text-[#0F172A] transition duration-200 hover:border-[#0D9488] hover:text-[#0D9488]"
            >
              Explore Features
            </a>
          </div>

          <div className="mt-12 flex flex-wrap gap-x-8 gap-y-4 border-t border-[#E2E8F0] pt-6">
            {[
              ['Centralized', 'Incident tracking'],
              ['Organized', 'Team workflows'],
              ['Accountable', 'Clear ownership'],
            ].map(([title, description]) => (
              <div key={title}>
                <p className="text-sm font-semibold text-[#0F172A]">{title}</p>
                <p className="mt-1 text-xs text-[#64748B]">{description}</p>
              </div>
            ))}
          </div>
        </div>

        {/* RIGHT SIDE - PRODUCT VISUAL */}
        <div className="flex min-w-0 items-center justify-center lg:col-span-6">
          <div className="relative w-full max-w-[500px] px-3 py-8 sm:px-6">

            {/* Background decoration */}
            <div className="absolute inset-8 rounded-full bg-[#0D9488]/[0.06] blur-3xl" />
            <div className="absolute right-10 top-4 h-24 w-24 rounded-full border border-[#0D9488]/10" />
            <div className="absolute bottom-5 left-4 h-16 w-16 rounded-full border border-[#0F172A]/10" />

            <div
              className="relative"
              style={{ perspective: '1400px' }}
            >
              <div
                onPointerMove={handlePointerMove}
                onPointerLeave={resetTilt}
                className="relative z-0 overflow-hidden rounded-2xl border border-[#E2E8F0] bg-white shadow-[0_35px_90px_-35px_rgba(15,23,42,0.30)] transition-transform duration-300 ease-out"
                style={{
                  transform: `rotateX(${tilt.x}deg) rotateY(${tilt.y}deg)`,
                  transformStyle: 'preserve-3d',
                }}
              >
                {/* Top accent */}
                <div className="h-1 w-full bg-gradient-to-r from-[#0F172A] via-[#0D9488] to-[#5EEAD4]" />

                <div className="p-5 sm:p-7">

                  {/* Header */}
                  <div className="flex items-center justify-between gap-3 border-b border-[#E2E8F0] pb-5">
                    <div className="flex min-w-0 items-center gap-3">
                      <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-[#0F172A] text-white shadow-md shadow-[#0F172A]/20">
                        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" className="h-6 w-6">
                          <rect x="4" y="3" width="16" height="18" rx="2.5" />
                          <path d="M8 8h8M8 12h5M8 16h3" />
                        </svg>
                      </div>

                      <div className="min-w-0">
                        <h2 className="truncate text-sm font-bold text-[#0F172A]">
                          Incident Command
                        </h2>
                        <p className="mt-1 text-xs text-[#64748B]">
                          Operational overview
                        </p>
                      </div>
                    </div>

                    <span className="flex shrink-0 items-center gap-2 rounded-full border border-[#0D9488]/20 bg-[#0D9488]/[0.07] px-3 py-1.5">
                      <span className="h-2 w-2 rounded-full bg-[#0D9488]" />
                      <span className="text-[10px] font-bold tracking-wide text-[#0D9488]">
                        DEMO
                      </span>
                    </span>
                  </div>

                  {/* Metrics */}
                  <div className="grid grid-cols-2 gap-3 py-6">
                    <div className="rounded-xl border border-[#E2E8F0] bg-[#F8FAFC] p-4">
                      <div className="flex items-center justify-between gap-2">
                        <p className="text-[11px] font-medium text-[#64748B]">
                          Avg. Resolution
                        </p>
                        <span className="text-[#0D9488]">↗</span>
                      </div>
                      <p className="mt-3 text-3xl font-bold tracking-tight text-[#0F172A]">
                        14<span className="ml-1 text-sm font-semibold text-[#64748B]">min</span>
                      </p>
                      <div className="mt-3 h-1.5 overflow-hidden rounded-full bg-[#E2E8F0]">
                        <div className="h-full w-[68%] rounded-full bg-[#0D9488]" />
                      </div>
                    </div>

                    <div className="rounded-xl border border-[#E2E8F0] bg-[#F8FAFC] p-4">
                      <div className="flex items-center justify-between gap-2">
                        <p className="text-[11px] font-medium text-[#64748B]">
                          Availability
                        </p>
                        <span className="text-[#0D9488]">✓</span>
                      </div>
                      <p className="mt-3 text-3xl font-bold tracking-tight text-[#0F172A]">
                        99.98<span className="text-base">%</span>
                      </p>
                      <div className="mt-3 h-1.5 overflow-hidden rounded-full bg-[#E2E8F0]">
                        <div className="h-full w-[99%] rounded-full bg-[#0D9488]" />
                      </div>
                    </div>
                  </div>

                  {/* Activity chart */}
                  <div className="rounded-xl border border-[#E2E8F0] p-4">
                    <div className="mb-5 flex items-center justify-between gap-2">
                      <div>
                        <h3 className="text-xs font-bold text-[#0F172A]">
                          Incident Activity
                        </h3>
                        <p className="mt-1 text-[10px] text-[#64748B]">
                          Illustrative activity overview
                        </p>
                      </div>
                      <span className="rounded-md bg-[#F1F5F9] px-2 py-1 text-[9px] font-semibold text-[#64748B]">
                        SAMPLE
                      </span>
                    </div>

                    <div className="flex h-[90px] items-end justify-between gap-2 px-1">
                      {[35, 55, 42, 75, 52, 88, 64, 95, 58, 76, 48, 83].map((height, index) => (
                        <div
                          key={index}
                          className="flex h-full flex-1 items-end"
                        >
                          <div
                            className={`w-full rounded-t-sm ${
                              index === 7 ? 'bg-[#0D9488]' : 'bg-[#0D9488]/20'
                            }`}
                            style={{ height: `${height}%` }}
                          />
                        </div>
                      ))}
                    </div>

                    <div className="mt-3 flex justify-between text-[9px] text-[#94A3B8]">
                      <span>Activity</span>
                      <span>Illustrative data</span>
                    </div>
                  </div>

                  {/* Recent incident */}
                  <div className="mt-4">
                    <div className="mb-3 flex items-center justify-between">
                      <h3 className="text-xs font-bold text-[#0F172A]">
                        Recent Incident
                      </h3>
                      <span className="text-[10px] text-[#64748B]">
                        PREVIEW
                      </span>
                    </div>

                    <div className="flex items-center gap-3 rounded-xl border border-[#0D9488]/20 bg-[#0D9488]/[0.04] p-3">
                      <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-[#0D9488]/10 text-[#0D9488]">
                        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" className="h-5 w-5">
                          <path d="m5 12 4 4L19 6" />
                        </svg>
                      </div>

                      <div className="min-w-0 flex-1">
                        <p className="truncate text-xs font-bold text-[#0F172A]">
                          INC-402 · Database Latency
                        </p>
                        <p className="mt-1 text-[10px] text-[#64748B]">
                          Successfully resolved
                        </p>
                      </div>

                      <span className="shrink-0 rounded-md bg-[#0D9488]/10 px-2 py-1 text-[9px] font-bold text-[#0D9488]">
                        RESOLVED
                      </span>
                    </div>
                  </div>
                </div>
              </div>

              {/* Floating badge - top */}
              <div className="absolute -right-1 top-2 z-10 flex items-center gap-2 rounded-xl border border-[#E2E8F0] bg-white px-3 py-3 shadow-xl shadow-[#0F172A]/10 sm:-right-5">
                <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-[#0D9488]/10 text-[#0D9488]">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className="h-5 w-5">
                    <path d="M12 3v3m0 12v3M3 12h3m12 0h3" />
                    <circle cx="12" cy="12" r="5" />
                  </svg>
                </div>
                <div>
                  <p className="text-[11px] font-bold text-[#0F172A]">Auto-Escalation</p>
                  <p className="mt-0.5 text-[10px] font-medium text-[#0D9488]">Active</p>
                </div>
              </div>

              {/* Floating badge - bottom */}
              <div className="absolute -bottom-3 -left-1 z-10 flex items-center gap-3 rounded-xl border border-[#E2E8F0] bg-white px-3 py-3 shadow-xl shadow-[#0F172A]/10 sm:-left-5">
                <span className="relative flex h-3 w-3 shrink-0">
                  <span className="absolute inline-flex h-full w-full animate-ping rounded-full bg-[#0D9488] opacity-40" />
                  <span className="relative h-3 w-3 rounded-full bg-[#0D9488]" />
                </span>
                <div>
                  <p className="text-[11px] font-bold text-[#0F172A]">
                    Workflow Status
                  </p>
                  <p className="mt-0.5 text-[10px] text-[#64748B]">
                    All systems organized
                  </p>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>
  )
}

export default HeroSection
