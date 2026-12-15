import { useCallback, useEffect, useState } from 'react'
import ErrorState from '../../components/ErrorState'
import LoadingState from '../../components/LoadingState'
import { rideApi } from '../../services/api'
import type { DriverAvailabilityResponse, DriverAvailabilityStatus, RideResponse } from '../../types/rides'

export default function AvailableRidesPage() {
  const [rides, setRides] = useState<RideResponse[]>([])
  const [currentRide, setCurrentRide] = useState<RideResponse | null>(null)
  const [availability, setAvailability] = useState<DriverAvailabilityStatus>('INACTIVE')
  const [loading, setLoading] = useState(true)
  const [updatingAvailability, setUpdatingAvailability] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const load = useCallback(async () => {
    try {
      const [ridesResponse, availabilityResponse, currentRideResponse] = await Promise.all([
        rideApi.get<RideResponse[]>('/api/rides/available'),
        rideApi.get<DriverAvailabilityResponse>('/api/rides/availability'),
        rideApi.get<RideResponse | null>('/api/rides/current'),
      ])
      setRides(ridesResponse.data)
      setAvailability(availabilityResponse.data.status)
      setCurrentRide(currentRideResponse.status === 204 ? null : currentRideResponse.data)
    } catch (caught: unknown) {
      setError(caught instanceof Error ? caught.message : 'Could not load available rides')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void load()
  }, [load])

  const activate = async () => {
    setUpdatingAvailability(true)
    setError(null)
    try {
      const response = await rideApi.patch<DriverAvailabilityResponse>('/api/rides/availability', {
        status: 'ACTIVE',
      })
      setAvailability(response.data.status)
    } catch (caught: unknown) {
      setError(caught instanceof Error ? caught.message : 'Could not update driver availability')
    } finally {
      setUpdatingAvailability(false)
    }
  }

  const accept = async (rideId: string) => {
    setError(null)
    try {
      await rideApi.post<RideResponse>(`/api/rides/${rideId}/accept`)
      await load()
    } catch (caught: unknown) {
      setError(caught instanceof Error ? caught.message : 'Could not accept ride')
    }
  }

  const start = async () => {
    if (!currentRide) return
    setError(null)
    try {
      await rideApi.post<RideResponse>(`/api/rides/${currentRide.id}/start`)
      await load()
    } catch (caught: unknown) {
      setError(caught instanceof Error ? caught.message : 'Could not start ride')
    }
  }

  const complete = async () => {
    if (!currentRide) return
    setError(null)
    try {
      await rideApi.post<RideResponse>(`/api/rides/${currentRide.id}/complete`)
      await load()
    } catch (caught: unknown) {
      setError(caught instanceof Error ? caught.message : 'Could not end ride')
    }
  }

  if (loading) return <LoadingState label="Loading available rides..." />
  if (error) return <ErrorState message={error} />

  return (
    <div>
      <h1 className="text-3xl font-bold">Available ride requests</h1>
      <div className="mt-4 flex items-center gap-4 rounded-xl border border-slate-200 bg-white p-4">
        <p className="text-sm">Driver status: <strong>{availability}</strong></p>
        {availability === 'INACTIVE' && (
          <button
            type="button"
            onClick={() => void activate()}
            disabled={updatingAvailability}
            className="rounded-xl bg-orange-700 px-4 py-2 text-sm font-semibold text-white transition hover:bg-orange-800 disabled:opacity-60"
          >
            {updatingAvailability ? 'Updating...' : 'Go active'}
          </button>
        )}
      </div>
      {currentRide && (
        <section className="mt-6 rounded-2xl border border-orange-200 bg-orange-50 p-5">
          <h2 className="font-semibold">Your current ride</h2>
          <p className="mt-2">{currentRide.pickup} to {currentRide.destination}</p>
          <p className="mt-1 text-sm text-slate-600">
            {new Date(currentRide.departureTime).toLocaleString()} · {currentRide.status}
          </p>
          {(currentRide.status === 'ACCEPTED' || currentRide.status === 'SHARING_OPEN') && (
            <button
              type="button"
              onClick={() => void start()}
              className="mt-4 rounded-xl bg-orange-700 px-4 py-2 text-sm font-semibold text-white hover:bg-orange-800"
            >
              Start ride
            </button>
          )}
          {currentRide.status === 'IN_PROGRESS' && (
            <button
              type="button"
              onClick={() => void complete()}
              className="mt-4 rounded-lg bg-emerald-700 px-4 py-2 text-sm font-semibold text-white"
            >
              End ride
            </button>
          )}
        </section>
      )}
      <div className="mt-6 space-y-3">
        {rides.length === 0 && <p className="text-sm text-slate-600">No rides are currently requested.</p>}
        {rides.map((ride) => (
          <article key={ride.id} className="rounded-2xl border border-orange-100 bg-white p-5 shadow-sm shadow-orange-950/[0.03]">
            <h2 className="font-semibold">{ride.pickup} to {ride.destination}</h2>
            <p className="mt-1 text-sm text-slate-600">Fare: {ride.proposedFare}</p>
            <button
              type="button"
              onClick={() => void accept(ride.id)}
              disabled={availability !== 'ACTIVE'}
              className="mt-4 rounded-xl bg-orange-700 px-4 py-2 text-sm font-semibold text-white hover:bg-orange-800 disabled:cursor-not-allowed disabled:opacity-50"
            >
              Accept ride
            </button>
          </article>
        ))}
      </div>
    </div>
  )
}
