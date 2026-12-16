
import { ShieldCheck, ClipboardList, Users, BarChart3, Code2, Database, Server, Globe } from "lucide-react";

const technologies = [
  { name: "React + TypeScript", category: "Frontend" },
  { name: "Tailwind CSS", category: "UI Styling" },
  { name: "Java 17", category: "Backend Language" },
  { name: "Spring Boot", category: "Backend Framework" },
  { name: "MySQL", category: "Database" },
  { name: "JWT", category: "Authentication" },
];

const capabilities = [
  {
    icon: ClipboardList,
    title: "Incident Management",
    description: "Create, track and manage incidents with clear priority and status information.",
  },
  {
    icon: Users,
    title: "Technician Assignment",
    description: "Assign incidents to technicians and monitor their availability and workload.",
  },
  {
    icon: ShieldCheck,
    title: "Role-Based Access",
    description: "Separate access for administrators, users and technicians.",
  },
  {
    icon: BarChart3,
    title: "Reports & Analytics",
    description: "Understand incident activity through organized reports and visual summaries.",
  },
];

export default function AboutPage() {
  return (
    <div className="min-h-screen bg-slate-50 p-6 text-slate-900 md:p-10">
      <div className="mx-auto max-w-6xl space-y-10">

        <section className="overflow-hidden rounded-3xl bg-slate-950 px-8 py-12 text-white md:px-12 md:py-16">
          <div className="max-w-3xl">
            <div className="mb-5 inline-flex items-center gap-2 rounded-full border border-blue-400/30 bg-blue-400/10 px-4 py-2 text-sm text-blue-300">
              <ShieldCheck size={16} />
              Incident Management System
            </div>
            <h1 className="text-4xl font-bold tracking-tight md:text-6xl">
              About <span className="text-blue-400">ResolveX</span>
            </h1>
            <p className="mt-6 text-base leading-8 text-slate-300 md:text-lg">
              ResolveX is an incident management platform designed to
              simplify incident reporting, technician assignment and
              resolution tracking through a centralized system.
            </p>
          </div>
        </section>

        <section className="grid gap-6 md:grid-cols-2">
          <div className="rounded-2xl border border-slate-200 bg-white p-7">
            <h2 className="text-xl font-bold">Our Purpose</h2>
            <p className="mt-4 leading-7 text-slate-600">
              The purpose of ResolveX is to provide a structured way to
              report incidents, manage responsibilities and monitor
              resolution progress. It helps administrators and technicians
              coordinate their work efficiently.
            </p>
          </div>

          <div className="rounded-2xl border border-slate-200 bg-white p-7">
            <h2 className="text-xl font-bold">Our Approach</h2>
            <p className="mt-4 leading-7 text-slate-600">
              ResolveX brings incident information, user management,
              technician coordination and reporting together in one
              centralized application with role-based access control.
            </p>
          </div>
        </section>

        <section>
          <div className="mb-6">
            <p className="text-sm font-semibold uppercase tracking-widest text-blue-600">
              Platform Capabilities
            </p>
            <h2 className="mt-2 text-3xl font-bold">What ResolveX offers</h2>
          </div>

          <div className="grid gap-5 sm:grid-cols-2">
            {capabilities.map((item) => {
              const Icon = item.icon;
              return (
                <div key={item.title} className="rounded-2xl border border-slate-200 bg-white p-6 transition hover:-translate-y-1 hover:shadow-lg">
                  <div className="mb-5 flex size-12 items-center justify-center rounded-xl bg-blue-50 text-blue-600">
                    <Icon size={23} />
                  </div>
                  <h3 className="text-lg font-bold">{item.title}</h3>
                  <p className="mt-2 leading-7 text-slate-600">
                    {item.description}
                  </p>
                </div>
              );
            })}
          </div>
        </section>

        <section>
          <div className="mb-6">
            <p className="text-sm font-semibold uppercase tracking-widest text-blue-600">
              Built With
            </p>
            <h2 className="mt-2 text-3xl font-bold">Technology Stack</h2>
          </div>

          <div className="grid grid-cols-2 gap-4 md:grid-cols-3">
            {technologies.map((tech) => (
              <div key={tech.name} className="rounded-xl border border-slate-200 bg-white p-5">
                <Code2 className="mb-3 text-blue-600" size={22} />
                <h3 className="font-semibold">{tech.name}</h3>
                <p className="mt-1 text-sm text-slate-500">{tech.category}</p>
              </div>
            ))}
          </div>
        </section>

        <section className="rounded-2xl border border-slate-200 bg-white p-7 md:p-9">
          <h2 className="text-2xl font-bold">System Architecture</h2>
          <p className="mt-2 text-slate-600">
            The application follows a frontend and backend architecture.
          </p>
          <div className="mt-7 grid gap-3 text-center md:grid-cols-3">
            <div className="rounded-xl bg-blue-50 p-6">
              <Globe className="mx-auto mb-3 text-blue-600" size={27} />
              <h3 className="font-bold">Frontend</h3>
              <p className="mt-1 text-sm text-slate-600">React + TypeScript</p>
            </div>
            <div className="rounded-xl bg-indigo-50 p-6">
              <Server className="mx-auto mb-3 text-indigo-600" size={27} />
              <h3 className="font-bold">Backend</h3>
              <p className="mt-1 text-sm text-slate-600">Spring Boot REST API</p>
            </div>
            <div className="rounded-xl bg-emerald-50 p-6">
              <Database className="mx-auto mb-3 text-emerald-600" size={27} />
              <h3 className="font-bold">Database</h3>
              <p className="mt-1 text-sm text-slate-600">MySQL</p>
            </div>
          </div>
        </section>

        <footer className="border-t border-slate-200 pt-6 text-center text-sm text-slate-500">
          ResolveX · Incident Management System
          <p className="mt-2">Created by Prabakaran S</p>
        </footer>
      </div>
    </div>
  );
}
