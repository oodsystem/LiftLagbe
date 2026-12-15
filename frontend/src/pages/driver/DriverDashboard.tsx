import { Link } from 'react-router-dom'

export default function DriverDashboard() {
  return (
    <div>
      <p className="text-sm font-semibold uppercase tracking-[0.16em] text-orange-700">Driver workspace</p>
      <h1 className="mt-1 text-3xl font-bold text-stone-900">Good to have you back</h1>
      <div className="mt-7 grid gap-4 sm:grid-cols-2">
        <Link to="/driver/available" className="rounded-2xl border border-orange-100 bg-white p-6 shadow-sm shadow-orange-950/[0.03] transition hover:-translate-y-0.5 hover:border-orange-300">
          <span className="text-xs font-semibold uppercase tracking-wide text-orange-700">Go online</span>
          <h2 className="mt-2 text-lg font-semibold text-stone-900">Available rides</h2>
          <p className="mt-2 text-sm text-stone-600">Review and accept passenger requests.</p>
        </Link>
        <Link to="/rides" className="rounded-2xl border border-orange-100 bg-white p-6 shadow-sm shadow-orange-950/[0.03] transition hover:-translate-y-0.5 hover:border-orange-300">
          <span className="text-xs font-semibold uppercase tracking-wide text-orange-700">Your activity</span>
          <h2 className="mt-2 text-lg font-semibold text-stone-900">Ride history</h2>
          <p className="mt-2 text-sm text-stone-600">Review completed and current rides.</p>
        </Link>
      </div>
    </div>
  )
}
