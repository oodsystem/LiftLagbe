import { useState, type FormEvent } from 'react'
import ErrorState from '../../components/ErrorState'
import { rideApi } from '../../services/api'
import type { RideResponse } from '../../types/rides'

export default function CreateRidePage() {
  const [pickup, setPickup] = useState('')
  const [destination, setDestination] = useState('')
  const [departureTime, setDepartureTime] = useState('')
  const [proposedFare, setProposedFare] = useState('')
  const [created, setCreated] = useState<RideResponse | null>(null)
  const [error, setError] = useState<string | null>(null)

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError(null)
    try {
      const response = await rideApi.post<RideResponse>('/api/rides', {
        pickup,
        destination,
        departureTime: new Date(departureTime).toISOString(),
        proposedFare,
      })
      setCreated(response.data)
    } catch (caught: unknown) {
      setError(caught instanceof Error ? caught.message : 'Could not create ride')
    }
  }

  return (
    <div>
      <p className="text-sm font-semibold uppercase tracking-[0.16em] text-orange-700">New request</p>
      <h1 className="mt-1 text-3xl font-bold text-stone-900">Create a ride</h1>
      {error && <div className="mt-5"><ErrorState message={error} /></div>}
      {created && (
        <div className="mt-5 rounded-2xl border border-green-200 bg-green-50 p-4 text-sm text-green-800">
          Ride {created.id} created with status {created.status}.
        </div>
      )}
      <form onSubmit={submit} className="mt-6 max-w-xl space-y-4 rounded-2xl border border-orange-100 bg-white p-6 shadow-sm shadow-orange-950/[0.03]">
        <label className="block text-sm font-medium text-stone-700">Pickup
          <input required value={pickup} onChange={(event) => setPickup(event.target.value)} className="mt-2 w-full rounded-xl border border-orange-200 px-3 py-2.5 outline-none focus:border-orange-500 focus:ring-4 focus:ring-orange-100" />
        </label>
        <label className="block text-sm font-medium text-stone-700">Destination
          <input required value={destination} onChange={(event) => setDestination(event.target.value)} className="mt-2 w-full rounded-xl border border-orange-200 px-3 py-2.5 outline-none focus:border-orange-500 focus:ring-4 focus:ring-orange-100" />
        </label>
        <label className="block text-sm font-medium text-stone-700">Departure date and time
          <input required type="datetime-local" value={departureTime} onChange={(event) => setDepartureTime(event.target.value)} className="mt-2 w-full rounded-xl border border-orange-200 px-3 py-2.5 outline-none focus:border-orange-500 focus:ring-4 focus:ring-orange-100" />
        </label>
        <label className="block text-sm font-medium text-stone-700">Proposed fare
          <input required type="number" min="0.01" step="0.01" value={proposedFare} onChange={(event) => setProposedFare(event.target.value)} className="mt-2 w-full rounded-xl border border-orange-200 px-3 py-2.5 outline-none focus:border-orange-500 focus:ring-4 focus:ring-orange-100" />
        </label>
        <button type="submit" className="rounded-xl bg-orange-700 px-4 py-3 font-semibold text-white shadow-sm shadow-orange-900/15 transition hover:bg-orange-800">Create ride</button>
      </form>
    </div>
  )
}
