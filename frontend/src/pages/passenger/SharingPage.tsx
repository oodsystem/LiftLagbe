import axios from 'axios'
import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import ErrorState from '../../components/ErrorState'
import LoadingState from '../../components/LoadingState'
import SeatLayout from '../../components/SeatLayout'
import { useAuth } from '../../contexts/AuthContext'
import { rideApi, sharingApi } from '../../services/api'
import type { RideResponse } from '../../types/rides'
import type {
  ManifestResponse,
  PassengerSeat,
  SharingRequestResponse,
  SharingStatus,
} from '../../types/sharing'

const primarySeatOptions: PassengerSeat[] = [
  'FRONT_PASSENGER',
  'REAR_LEFT',
  'REAR_RIGHT',
]

const allSeats: PassengerSeat[] = [
  'FRONT_PASSENGER',
  'REAR_LEFT',
  'REAR_MIDDLE',
  'REAR_RIGHT',
]

function getErrorMessage(caught: unknown, fallback: string): string {
  if (!axios.isAxiosError(caught)) {
    return caught instanceof Error ? caught.message : fallback
  }
  if (caught.response?.status === 401) {
    return 'The Ride or Sharing service rejected this request. If signing in again does not help, verify that Auth, Ride, and Sharing use the same JWT_SECRET and recreate them together.'
  }
  const responseData: unknown = caught.response?.data
  if (
    responseData
    && typeof responseData === 'object'
    && 'message' in responseData
    && typeof responseData.message === 'string'
  ) {
    return responseData.message
  }
  return caught.message || fallback
}

export default function SharingPage() {
  const { user } = useAuth()
  const [searchParams, setSearchParams] = useSearchParams()
  const rideId = searchParams.get('rideId') ?? ''
  const [passengerRides, setPassengerRides] = useState<RideResponse[]>([])
  const [currentRide, setCurrentRide] = useState<RideResponse | null>(null)
  const [currentRideError, setCurrentRideError] = useState<string | null>(null)
  const [availableRides, setAvailableRides] = useState<RideResponse[]>([])
  const [manifest, setManifest] = useState<ManifestResponse | null>(null)
  const [primarySeat, setPrimarySeat] = useState<PassengerSeat | null>(null)
  const [offeredSeats, setOfferedSeats] = useState<PassengerSeat[]>([])
  const [requests, setRequests] = useState<SharingRequestResponse[]>([])
  const [activeRequest, setActiveRequest] = useState<SharingRequestResponse | null>(null)
  const [myRequest, setMyRequest] = useState<SharingRequestResponse | null>(null)
  const [loadingPassengerRides, setLoadingPassengerRides] = useState(true)
  const [loadingAvailableRides, setLoadingAvailableRides] = useState(true)
  const [loadedManifestRideId, setLoadedManifestRideId] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [availableRidesError, setAvailableRidesError] = useState<string | null>(null)
  const [requestStatusError, setRequestStatusError] = useState<string | null>(null)
  const [message, setMessage] = useState<string | null>(null)

  useEffect(() => {
    if (!user) return
    let active = true
    const loadCurrentRide = async () => {
      try {
        const response = await rideApi.get<RideResponse | null>('/api/rides/current')
        if (active) {
          setCurrentRide(response.status === 204 ? null : response.data)
          setCurrentRideError(null)
        }
      } catch (caught: unknown) {
        if (active) setCurrentRideError(getErrorMessage(caught, 'Could not load your current ride'))
      }
    }
    void loadCurrentRide()
    const intervalId = window.setInterval(() => void loadCurrentRide(), 10000)
    return () => {
      active = false
      window.clearInterval(intervalId)
    }
  }, [user])

  useEffect(() => {
    if (!rideId) return
    let active = true
    rideApi.get<RideResponse[]>('/api/rides/passenger/history')
      .then((response) => {
        if (active) setPassengerRides(response.data)
      })
      .catch((caught: unknown) => {
        if (active) setError(getErrorMessage(caught, 'Could not load your rides'))
      })
      .finally(() => {
        if (active) setLoadingPassengerRides(false)
      })
    return () => {
      active = false
    }
  }, [rideId])

  useEffect(() => {
    let active = true
    rideApi.get<RideResponse[]>('/api/rides/sharing/available')
      .then((response) => {
        if (active) {
          setAvailableRides(response.data)
          setAvailableRidesError(null)
        }
      })
      .catch((caught: unknown) => {
        if (active) setAvailableRidesError(getErrorMessage(caught, 'Could not load shared rides'))
      })
      .finally(() => {
        if (active) setLoadingAvailableRides(false)
      })
    return () => {
      active = false
    }
  }, [rideId])

  useEffect(() => {
    if (!rideId) return

    let active = true
    sharingApi.get<ManifestResponse>(`/api/sharing/rides/${rideId}`)
      .then((response) => {
        if (active) {
          setManifest(response.data)
          setPrimarySeat(response.data.primarySeat)
          setOfferedSeats(response.data.offeredSeats)
          setLoadedManifestRideId(rideId)
          setError(null)
        }
      })
      .catch((caught: unknown) => {
        if (!active) return
        if (axios.isAxiosError(caught) && caught.response?.status === 404) {
          setManifest(null)
          setPrimarySeat(null)
          setOfferedSeats([])
          setLoadedManifestRideId(rideId)
          setError(null)
          return
        }
        setLoadedManifestRideId(rideId)
        setError(getErrorMessage(caught, 'Could not load seat sharing'))
      })
    return () => {
      active = false
    }
  }, [rideId])

  const ride = passengerRides.find((item) => item.id === rideId)
    ?? availableRides.find((item) => item.id === rideId)
  const isPrimaryPassenger = !loadingPassengerRides && Boolean(user && ride?.passengerId === user.id)
  const canConfigure = isPrimaryPassenger
    && (ride?.status === 'ACCEPTED' || ride?.status === 'SHARING_OPEN')

  useEffect(() => {
    if (!user) return
    let active = true
    const loadActiveRequest = async () => {
      try {
        const response = await sharingApi.get<SharingRequestResponse>(
          '/api/sharing/requests/mine/active',
        )
        if (active) {
          setActiveRequest(response.data)
          setRequestStatusError(null)
        }
      } catch (caught: unknown) {
        if (!active) return
        if (axios.isAxiosError(caught) && caught.response?.status === 404) {
          setActiveRequest(null)
          setRequestStatusError(null)
          return
        }
        setRequestStatusError(getErrorMessage(caught, 'Could not load your seat request'))
      }
    }
    void loadActiveRequest()
    const intervalId = window.setInterval(() => void loadActiveRequest(), 10000)
    return () => {
      active = false
      window.clearInterval(intervalId)
    }
  }, [user])

  useEffect(() => {
    if (loadedManifestRideId !== rideId || !manifest || !isPrimaryPassenger) return
    let active = true
    sharingApi.get<SharingRequestResponse[]>(`/api/sharing/rides/${rideId}/requests`)
      .then((response) => {
        if (active) setRequests(response.data)
      })
      .catch((caught: unknown) => {
        if (active) setError(getErrorMessage(caught, 'Could not load seat requests'))
      })
    return () => {
      active = false
    }
  }, [isPrimaryPassenger, loadedManifestRideId, manifest, rideId])

  useEffect(() => {
    if (
      !rideId
      || loadedManifestRideId !== rideId
      || !manifest
      || loadingPassengerRides
      || isPrimaryPassenger
    ) return
    let active = true
    const loadMyRequest = async () => {
      try {
        const response = await sharingApi.get<SharingRequestResponse>(
          `/api/sharing/rides/${rideId}/my-request`,
        )
        if (active) {
          setMyRequest(response.data)
          setRequestStatusError(null)
        }
      } catch (caught: unknown) {
        if (!active) return
        if (axios.isAxiosError(caught) && caught.response?.status === 404) {
          setMyRequest(null)
          return
        }
        setRequestStatusError(getErrorMessage(caught, 'Could not load your seat request'))
      }
    }
    void loadMyRequest()
    const intervalId = window.setInterval(() => void loadMyRequest(), 10000)
    return () => {
      active = false
      window.clearInterval(intervalId)
    }
  }, [isPrimaryPassenger, loadedManifestRideId, loadingPassengerRides, manifest, rideId])

  const toggleOfferedSeat = (seat: PassengerSeat) => {
    setOfferedSeats((current) => {
      if (current.includes(seat)) return current.filter((item) => item !== seat)
      if (current.length >= 3) return current
      return [...current, seat]
    })
  }

  const enableSharing = async () => {
    if (!ride || !primarySeat) {
      setError('Select your primary seat first.')
      return
    }
    if (offeredSeats.length === 0) {
      setError('Select at least one seat to offer.')
      return
    }
    if (offeredSeats.includes(primarySeat)) {
      setError('Your primary seat cannot be offered.')
      return
    }
    if (offeredSeats.length === 1 && offeredSeats[0] === 'REAR_MIDDLE') {
      setError('Rear-middle cannot be the only offered seat.')
      return
    }

    setSubmitting(true)
    setError(null)
    setMessage(null)
    try {
      if (manifest?.primarySeat !== primarySeat && !manifest?.sharingEnabled) {
        const seatResponse = await sharingApi.patch<ManifestResponse>(
          `/api/sharing/rides/${ride.id}/primary-seat`,
          { seat: primarySeat },
        )
        setManifest(seatResponse.data)
      }

      const configuration = await sharingApi.patch<ManifestResponse>(
        `/api/sharing/rides/${ride.id}/configuration`,
        { enabled: true, offeredSeats },
      )
      setManifest(configuration.data)

      const openedRide = await rideApi.post<RideResponse>(`/api/rides/${ride.id}/sharing`)
      setPassengerRides((current) => current.map((item) => item.id === openedRide.data.id
        ? openedRide.data
        : item))
      setMessage('Seat sharing is open. Other passengers can now request an offered seat.')
    } catch (caught: unknown) {
      setError(getErrorMessage(caught, 'Could not enable seat sharing'))
    } finally {
      setSubmitting(false)
    }
  }

  const requestSeat = async (seat: PassengerSeat) => {
    setSubmitting(true)
    setError(null)
    setMessage(null)
    try {
      const response = await sharingApi.post<SharingRequestResponse>(
        `/api/sharing/rides/${rideId}/requests`,
        { seat },
      )
      setMyRequest(response.data)
      setActiveRequest(response.data)
      setMessage(`Request for ${seat.replaceAll('_', ' ')} sent. Waiting for the primary passenger to respond.`)
      setRequests((current) => [...current, response.data])
    } catch (caught: unknown) {
      setError(getErrorMessage(caught, 'Could not request this seat'))
    } finally {
      setSubmitting(false)
    }
  }

  const decideRequest = async (requestId: string, status: Extract<SharingStatus, 'ACCEPTED' | 'REJECTED'>) => {
    setSubmitting(true)
    setError(null)
    try {
      const response = await sharingApi.patch<ManifestResponse>(
        `/api/sharing/rides/${rideId}/requests/${requestId}`,
        { status },
      )
      setManifest(response.data)
      const updatedRequests = await sharingApi.get<SharingRequestResponse[]>(
        `/api/sharing/rides/${rideId}/requests`,
      )
      setRequests(updatedRequests.data)
    } catch (caught: unknown) {
      setError(getErrorMessage(caught, 'Could not update seat request'))
    } finally {
      setSubmitting(false)
    }
  }

  if (rideId && (loadedManifestRideId !== rideId || loadingPassengerRides || loadingAvailableRides)) {
    return <LoadingState label="Loading seat-sharing details..." />
  }

  if (!rideId) {
    return (
      <div>
        <h1 className="text-3xl font-bold">Seat sharing</h1>
        <p className="mt-2 text-slate-600">Choose an open ride to request one of its offered seats.</p>
        {currentRideError && <div className="mt-5"><ErrorState message={currentRideError} /></div>}
        {currentRide && (
          <section className="mt-5 rounded-2xl border border-orange-200 bg-orange-50 p-5">
            <h2 className="font-semibold">Your current ride</h2>
            <p className="mt-2">{currentRide.pickup} to {currentRide.destination}</p>
            <p className="mt-1 text-sm text-slate-600">
              {new Date(currentRide.departureTime).toLocaleString()} · {currentRide.status}
            </p>
          </section>
        )}
        {availableRidesError && <div className="mt-5"><ErrorState message={availableRidesError} /></div>}
        {requestStatusError && <div className="mt-5"><ErrorState message={requestStatusError} /></div>}
        {activeRequest && (
          <div role="status" className="mt-5 rounded-2xl border border-orange-200 bg-orange-50 p-4 text-sm text-orange-950">
            Your seat request is {activeRequest.status.toLowerCase()} for seat {activeRequest.seat.replaceAll('_', ' ')}.
            {activeRequest.status === 'ACCEPTED'
              ? ' Your seat is reserved until this ride ends; you cannot request another seat meanwhile.'
              : ' You can request another ride after this request is decided.'}
            {availableRides.some((item) => item.id === activeRequest.rideId) && (
              <button
                type="button"
                onClick={() => setSearchParams({ rideId: activeRequest.rideId })}
                className="ml-2 font-semibold underline"
              >
                View request
              </button>
            )}
          </div>
        )}
        {loadingAvailableRides ? (
          <div className="mt-6"><LoadingState label="Loading shared rides..." /></div>
        ) : availableRidesError ? null : (
          <div className="mt-6 space-y-3">
            {availableRides.length === 0 && (
              <p className="rounded-xl border border-slate-200 bg-white p-6 text-sm text-slate-600">
                There are no rides currently open for seat sharing.
              </p>
            )}
            {availableRides.map((availableRide) => (
              <article key={availableRide.id} className="rounded-xl border border-slate-200 bg-white p-5">
                <h2 className="font-semibold">{availableRide.pickup} to {availableRide.destination}</h2>
                <p className="mt-1 text-sm text-slate-600">
                  {new Date(availableRide.departureTime).toLocaleString()} · Fare {availableRide.proposedFare}
                </p>
                <button
                  type="button"
                  onClick={() => setSearchParams({ rideId: availableRide.id })}
                  className="mt-4 rounded-xl bg-orange-700 px-4 py-2 text-sm font-semibold text-white hover:bg-orange-800"
                >
                  View offered seats
                </button>
              </article>
            ))}
          </div>
        )}
      </div>
    )
  }

  if (!ride) {
    return (
      <div>
        <button type="button" onClick={() => setSearchParams({})} className="mb-4 text-sm font-semibold text-orange-800">
          Back to shared rides
        </button>
        <ErrorState message="Ride not found or no longer available for seat sharing." />
      </div>
    )
  }

  const occupiedSeats = new Set(
    manifest?.occupants
      .filter((occupant) => occupant.status === 'ACCEPTED')
      .map((occupant) => occupant.seat) ?? [],
  )
  const requestableSeats = (manifest?.offeredSeats ?? [])
    .filter((seat) => !occupiedSeats.has(seat))
  const requestForCurrentRide = myRequest?.rideId === rideId
    ? myRequest
    : activeRequest?.rideId === rideId
      ? activeRequest
      : null

  return (
    <div>
      <button type="button" onClick={() => setSearchParams({})} className="mb-4 text-sm font-semibold text-orange-800">
        Back to shared rides
      </button>
      <h1 className="text-3xl font-bold">Seat sharing</h1>
      {currentRideError && <div className="mt-5"><ErrorState message={currentRideError} /></div>}
      {currentRide && (
        <section className="mt-5 max-w-2xl rounded-2xl border border-orange-200 bg-orange-50 p-5">
          <h2 className="font-semibold">Your current ride</h2>
          <p className="mt-2">{currentRide.pickup} to {currentRide.destination}</p>
          <p className="mt-1 text-sm text-slate-600">
            {new Date(currentRide.departureTime).toLocaleString()} · {currentRide.status}
          </p>
        </section>
      )}
      <h2 className="mt-3 text-lg font-semibold">{ride.pickup} to {ride.destination}</h2>
      <p className="mt-1 text-sm text-slate-600">
        {new Date(ride.departureTime).toLocaleString()} · Fare {ride.proposedFare}
      </p>
      {error && <div className="mt-5"><ErrorState message={error} /></div>}
      {requestStatusError && <div className="mt-5"><ErrorState message={requestStatusError} /></div>}
      {message && <p role="status" className="mt-4 rounded-lg bg-green-50 p-3 text-sm text-green-800">{message}</p>}

      {canConfigure && (
        <section className="mt-6 max-w-2xl rounded-2xl border border-slate-200 bg-white p-5">
          <h3 className="text-lg font-semibold">Configure seats for other passengers</h3>
          <p className="mt-1 text-sm text-slate-600">Choose your seat first, then select which seats are available to request.</p>
          <div className="mt-4">
            <p className="text-sm font-medium">Your primary seat</p>
            <div className="mt-2 flex flex-wrap gap-2">
              {primarySeatOptions.map((seat) => (
                <button
                  key={seat}
                  type="button"
                  disabled={Boolean(manifest?.sharingEnabled)}
                  onClick={() => setPrimarySeat(seat)}
                  className={`rounded-xl border px-3 py-2 text-sm ${primarySeat === seat ? 'border-orange-700 bg-orange-50 text-orange-900' : 'border-stone-300'} disabled:cursor-not-allowed disabled:opacity-60`}
                >
                  {seat.replaceAll('_', ' ')}
                </button>
              ))}
            </div>
          </div>
          <div className="mt-5">
            <p className="text-sm font-medium">Seats to offer (up to three)</p>
            <div className="mt-2 grid gap-2 sm:grid-cols-2">
              {allSeats.map((seat) => (
                <label key={seat} className="flex items-center gap-2 text-sm">
                  <input
                    type="checkbox"
                    checked={offeredSeats.includes(seat)}
                    disabled={seat === primarySeat || (!offeredSeats.includes(seat) && offeredSeats.length >= 3)}
                    onChange={() => toggleOfferedSeat(seat)}
                  />
                  {seat.replaceAll('_', ' ')}
                </label>
              ))}
            </div>
          </div>
          <button
            type="button"
            onClick={() => void enableSharing()}
            disabled={submitting || !primarySeat || offeredSeats.length === 0}
            className="mt-5 rounded-xl bg-orange-700 px-4 py-3 text-sm font-semibold text-white hover:bg-orange-800 disabled:opacity-60"
          >
            {submitting ? 'Saving...' : manifest?.sharingEnabled ? 'Update offered seats' : 'Enable seat sharing'}
          </button>
        </section>
      )}

      {manifest && (
        <div className="mt-6 max-w-2xl">
          <SeatLayout manifest={manifest} proposedFare={ride.proposedFare} />
        </div>
      )}

      {isPrimaryPassenger && manifest && (
        <section className="mt-6 max-w-2xl rounded-2xl border border-slate-200 bg-white p-5">
          <h3 className="text-lg font-semibold">Seat requests</h3>
          {requests.length === 0 ? (
            <p className="mt-2 text-sm text-slate-600">No passenger requests yet.</p>
          ) : (
            <div className="mt-3 space-y-3">
              {requests.map((request) => (
                <div key={request.id} className="flex flex-wrap items-center justify-between gap-3 border-t border-slate-100 pt-3">
                  <p className="text-sm">
                    {request.seat.replaceAll('_', ' ')} · {request.status}
                  </p>
                  {request.status === 'PENDING' && (
                    <div className="flex gap-2">
                      <button
                        type="button"
                        disabled={submitting}
                        onClick={() => void decideRequest(request.id, 'ACCEPTED')}
                        className="rounded-lg bg-green-700 px-3 py-2 text-sm font-semibold text-white disabled:opacity-60"
                      >
                        Accept
                      </button>
                      <button
                        type="button"
                        disabled={submitting}
                        onClick={() => void decideRequest(request.id, 'REJECTED')}
                        className="rounded-lg border border-slate-300 px-3 py-2 text-sm font-semibold disabled:opacity-60"
                      >
                        Reject
                      </button>
                    </div>
                  )}
                </div>
              ))}
            </div>
          )}
        </section>
      )}

      {!isPrimaryPassenger && manifest?.sharingEnabled && (
        <section className="mt-6 max-w-2xl rounded-2xl border border-slate-200 bg-white p-5">
          <h3 className="text-lg font-semibold">Request an available seat</h3>
          {requestForCurrentRide && (
            <p role="status" className="mt-2 text-sm text-slate-700">
              Your request for this ride is {requestForCurrentRide.status.toLowerCase()}.
              {requestForCurrentRide.status === 'ACCEPTED'
                ? ' Your seat is reserved until the ride ends.'
                : requestForCurrentRide.status === 'PENDING'
                  ? ' Waiting for the primary passenger to respond.'
                  : ' You cannot submit another request for this ride.'}
            </p>
          )}
          {activeRequest && activeRequest.rideId !== rideId && (
            <p className="mt-2 text-sm text-slate-700">
              You already have a {activeRequest.status.toLowerCase()} seat request. Resolve it before requesting another ride.
            </p>
          )}
          {requestForCurrentRide || activeRequest ? null : requestableSeats.length === 0 ? (
            <p className="mt-2 text-sm text-slate-600">All offered seats are currently occupied.</p>
          ) : (
            <div className="mt-3 flex flex-wrap gap-2">
              {requestableSeats.map((seat) => (
                <button
                  key={seat}
                  type="button"
                  disabled={submitting}
                  onClick={() => void requestSeat(seat)}
                  className="rounded-xl bg-orange-700 px-4 py-2 text-sm font-semibold text-white hover:bg-orange-800 disabled:opacity-60"
                >
                  Request {seat.replaceAll('_', ' ')}
                </button>
              ))}
            </div>
          )}
        </section>
      )}
    </div>
  )
}
