import { Link } from 'react-router-dom'
import { useAuth } from '../../contexts/AuthContext'

export default function PassengerDashboard() {
  const { user } = useAuth()
  return (
    <div>
      <p className="text-sm font-semibold uppercase tracking-[0.16em] text-orange-700">Passenger workspace</p>
      <h1 className="mt-1 text-3xl font-bold text-stone-900">Where are you heading?</h1>
      <p className="mt-2 text-stone-600">Welcome, {user?.fullName}. Find a ride or share an open seat.</p>
      <div className="mt-7 grid gap-4 sm:grid-cols-2">
        <Link to="/passenger/create-ride" className="rounded-2xl border border-orange-100 bg-white p-6 shadow-sm shadow-orange-950/[0.03] transition hover:-translate-y-0.5 hover:border-orange-300">
          <span className="text-xs font-semibold uppercase tracking-wide text-orange-700">New request</span>
          <h2 className="mt-2 text-lg font-semibold text-stone-900">Create a ride request</h2>
          <p className="mt-2 text-sm text-stone-600">Set your pickup, destination, departure time, and fare.</p>
        </Link>
        <Link to="/rides" className="rounded-2xl border border-orange-100 bg-white p-6 shadow-sm shadow-orange-950/[0.03] transition hover:-translate-y-0.5 hover:border-orange-300">
          <span className="text-xs font-semibold uppercase tracking-wide text-orange-700">Your activity</span>
          <h2 className="mt-2 text-lg font-semibold text-stone-900">View my rides</h2>
          <p className="mt-2 text-sm text-stone-600">Follow ride status and trips joined through seat sharing.</p>
        </Link>
      </div>
    </div>
  )
}
