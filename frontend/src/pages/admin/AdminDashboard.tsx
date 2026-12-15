import { Link } from 'react-router-dom'

export default function AdminDashboard() {
  return (
    <div>
      <p className="text-sm font-semibold uppercase tracking-[0.16em] text-orange-700">Control center</p>
      <h1 className="mt-1 text-3xl font-bold text-stone-900">Admin overview</h1>
      <p className="mt-2 text-sm text-stone-600">Review ride history, manage users, and track income.</p>
      <div className="mt-6 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <Link
          to="/rides"
          className="rounded-2xl border border-orange-100 bg-white p-5 shadow-sm shadow-orange-950/[0.03] transition hover:-translate-y-0.5 hover:border-orange-300"
        >
          <h2 className="font-semibold text-stone-900">All rides</h2>
          <p className="mt-2 text-sm text-stone-600">Browse complete ride history and participants.</p>
        </Link>
        <Link
          to="/admin/users"
          className="rounded-2xl border border-orange-100 bg-white p-5 shadow-sm shadow-orange-950/[0.03] transition hover:-translate-y-0.5 hover:border-orange-300"
        >
          <h2 className="font-semibold text-stone-900">User management</h2>
          <p className="mt-2 text-sm text-stone-600">Search all accounts and block or restore access.</p>
        </Link>
        <Link
          to="/admin/pending"
          className="rounded-2xl border border-orange-100 bg-white p-5 shadow-sm shadow-orange-950/[0.03] transition hover:-translate-y-0.5 hover:border-orange-300"
        >
          <h2 className="font-semibold text-stone-900">Pending approvals</h2>
          <p className="mt-2 text-sm text-stone-600">Review new user and driver applications.</p>
        </Link>
        <Link
          to="/payments"
          className="rounded-2xl border border-orange-100 bg-white p-5 shadow-sm shadow-orange-950/[0.03] transition hover:-translate-y-0.5 hover:border-orange-300"
        >
          <h2 className="font-semibold text-stone-900">Payments</h2>
          <p className="mt-2 text-sm text-stone-600">Review 10% commission receivables and driver earnings.</p>
        </Link>
      </div>
    </div>
  )
}
