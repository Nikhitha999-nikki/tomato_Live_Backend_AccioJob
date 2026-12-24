import { motion } from 'framer-motion'
import { ArrowRight, MapPin, PackageCheck, Radio, ShieldCheck } from 'lucide-react'
import { Link } from 'react-router-dom'

export function LandingPage() {
  return (
    <main>
      <section className="relative overflow-hidden px-4 pb-16 pt-12 lg:px-6 lg:pt-20">
        <div className="hero-orb hero-orb-one" />
        <div className="hero-orb hero-orb-two" />
        <div className="mx-auto grid max-w-7xl items-center gap-10 lg:grid-cols-[1.05fr_.95fr]">
          <motion.div initial={{ opacity: 0, y: 18 }} animate={{ opacity: 1, y: 0 }}>
            <div className="mb-5 inline-flex items-center gap-2 rounded-full border border-red-100 bg-white px-4 py-2 text-sm font-bold text-red-600 shadow-sm">
              <Radio size={15} /> Live dispatch & tracking
            </div>
            <h1 className="max-w-3xl text-5xl font-black leading-[1.05] tracking-tight text-slate-950 sm:text-6xl">
              Dinner, delivered <span className="text-tomato-500">while you track it.</span>
            </h1>
            <p className="mt-6 max-w-xl text-lg leading-8 text-slate-600">
              Create an order, follow its live status and see a data-driven ETA through the Tomato Live backend.
            </p>
            <div className="mt-8 flex flex-wrap gap-3">
              <Link className="btn-primary px-5 py-3" to="/customer">
                Start an order <ArrowRight size={18} />
              </Link>
              <Link className="btn-secondary px-5 py-3" to="/login">Sign in</Link>
            </div>
          </motion.div>
          <motion.div
            initial={{ opacity: 0, scale: .96 }}
            animate={{ opacity: 1, scale: 1 }}
            className="relative mx-auto w-full max-w-lg"
          >
            <div className="rounded-[2.25rem] border border-white bg-white p-5 shadow-[0_24px_70px_rgba(15,23,42,.14)]">
              <div className="flex items-center justify-between rounded-2xl bg-slate-950 p-5 text-white">
                <div>
                  <p className="text-xs text-slate-400">Delivery in progress</p>
                  <p className="mt-1 text-2xl font-black">18 min</p>
                </div>
                <div className="grid h-12 w-12 place-items-center rounded-full bg-red-500">
                  <MapPin size={22} />
                </div>
              </div>
              <div className="py-5">
                <div className="flex items-center gap-3 rounded-2xl border border-slate-100 p-4">
                  <PackageCheck className="text-emerald-500" />
                  <div className="flex-1">
                    <p className="text-sm font-bold">Order accepted</p>
                    <p className="text-xs text-slate-500">Backend status update</p>
                  </div>
                  <span className="h-2.5 w-2.5 rounded-full bg-emerald-500" />
                </div>
              </div>
            </div>
          </motion.div>
        </div>
      </section>
      <section className="border-y border-slate-100 bg-white px-4 py-8 lg:px-6">
        <div className="mx-auto grid max-w-7xl gap-4 sm:grid-cols-3">
          {[
            [ShieldCheck, 'Secure JWT', 'Role-aware API access'],
            [Radio, 'Live tracking', 'SSE status and location'],
            [PackageCheck, 'Real orders', 'No fake status data'],
          ].map(([Icon, title, text]) => (
            <div key={String(title)} className="flex items-center gap-3 rounded-2xl p-4">
              <span className="grid h-11 w-11 place-items-center rounded-xl bg-red-50 text-red-500">
                {<Icon size={20} />}
              </span>
              <div><p className="font-bold text-slate-900">{String(title)}</p><p className="text-sm text-slate-500">{String(text)}</p></div>
            </div>
          ))}
        </div>
      </section>
    </main>
  )
}
