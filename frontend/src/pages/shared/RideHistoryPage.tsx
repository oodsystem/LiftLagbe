import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import ErrorState from '../../components/ErrorState'
import LoadingState from '../../components/LoadingState'
import { useAuth } from '../../contexts/AuthContext'
import { rideApi } from '../../services/api'
import type { RideResponse } from '../../types/rides'

function statusStyle(status: RideResponse['status']) {
  if (status === 'COMPLETED') return 'bg-emerald-50 text-emerald-800'
  if (status === 'CANCELLED' || status === 'REJECTED') return 'bg-stone-100 text-stone-600'
  return 'bg-orange-100 text-orange-900'
}

export default function RideHistoryPage() {
  const { user } = useAuth()
  const isAdmin = user?.roles.includes('ADMIN') ?? false
  const isDriver = user?.roles.includes('DRIVER') ?? false
  const endpoint = isAdmin
    ? '/api/rides/admin/history'
    : isDriver
      ? '/api/rides/driver/history'
      : '/api/rides/passenger/history'
  const [rides, setRides] = useState<RideResponse[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [reload, setReload] = useState(0)

  useEffect(() => {
    let active = true
    rideApi.get<RideResponse[]>(endpoint)
      .then((response) => {
        if (active) setRides(response.data)
      })
      .catch((caught: unknown) => {
        if (active) setError(caught instanceof Error ? caught.message : 'Could not load ride history')
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [endpoint, reload])

  const title = isAdmin ? 'All ride history' : isDriver ? 'Driver ride history' : 'My rides'

  return (
    <section>
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p className="text-sm font-semibold uppercase tracking-[0.16em] text-orange-700">Ride records</p>
          <h1 className="mt-1 text-3xl font-bold text-stone-900">{title}</h1>
          <p className="mt-2 text-sm text-stone-600">
            {isAdmin
              ? 'Every ride request, including passenger, driver, fare, and current status.'
              : 'Your ride requests and completed trips, including rides joined through seat sharing.'}
          </p>
        </div>
        <button
          type="button"
          onClick={() => {
            setLoading(true)
            setError(null)
            setReload((current) => current + 1)
          }}
          className="rounded-xl border border-orange-200 bg-white px-4 py-2 text-sm font-semibold text-orange-900 hover:bg-orange-50"
        >
          Refresh
        </button>
      </div>

      {error && <div className="mt-5"><ErrorState message={error} /></div>}
      {loading && <div className="mt-5"><LoadingState label="Loading ride history..." /></div>}
      {!loading && !error && rides.length === 0 && (
        <p className="mt-6 rounded-2xl border border-orange-100 bg-white p-6 text-sm text-stone-600">
          No rides found.
        </p>
      )}
      <div className="mt-5 grid gap-4">
        {rides.map((ride) => (
          <article key={ride.id} className="rounded-2xl border border-orange-100 bg-white p-5 shadow-sm shadow-orange-950/[0.03]">
            <header className="flex flex-wrap items-start justify-between gap-3">
              <div>
                <h2 className="text-lg font-semibold text-stone-900">{ride.pickup} <span className="text-orange-700">to</span> {ride.destination}</h2>
                <p className="mt-1 text-sm text-stone-500">
                  {new Date(ride.departureTime).toLocaleString()}
                </p>
              </div>
              <span className={`rounded-full px-3 py-1 text-xs font-semibold ${statusStyle(ride.status)}`}>
                {ride.status.replaceAll('_', ' ')}
              </span>
            </header>
            <dl className={`mt-4 grid gap-3 text-sm ${isAdmin ? 'sm:grid-cols-4' : 'sm:grid-cols-2'}`}>
              <div>
                <dt className="text-xs text-stone-500">Fare</dt>
                <dd className="mt-1 font-semibold text-stone-800">{ride.proposedFare}</dd>
              </div>
              <div>
                <dt className="text-xs text-stone-500">{isDriver ? 'Passenger' : 'Driver'}</dt>
                <dd className="mt-1 break-all font-medium text-stone-700">
                  {isDriver ? ride.passengerId : ride.driverId ?? 'Not assigned'}
                </dd>
              </div>
              {isAdmin && (
                <>
                  <div>
                    <dt className="text-xs text-stone-500">Passenger ID</dt>
                    <dd className="mt-1 break-all font-medium text-stone-700">{ride.passengerId}</dd>
                  </div>
                  <div>
                    <dt className="text-xs text-stone-500">Driver ID</dt>
                    <dd className="mt-1 break-all font-medium text-stone-700">{ride.driverId ?? 'Not assigned'}</dd>
                  </div>
                </>
              )}
            </dl>
            {!isDriver && !isAdmin && (ride.status === 'ACCEPTED' || ride.status === 'SHARING_OPEN') && (
              <Link
                to={`/passenger/sharing?rideId=${encodeURIComponent(ride.id)}`}
                className="mt-4 inline-flex rounded-xl bg-orange-700 px-4 py-2 text-sm font-semibold text-white hover:bg-orange-800"
              >
                View seat sharing
              </Link>
            )}
          </article>
        ))}
      </div>
    </section>
  )
}
