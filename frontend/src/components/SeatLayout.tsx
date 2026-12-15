import type { ManifestResponse, PassengerSeat } from '../types/sharing'

interface SeatLayoutProps {
  manifest: ManifestResponse | null
  proposedFare?: string
}

const seatDefinitions: PassengerSeat[] = [
  'FRONT_PASSENGER',
  'REAR_LEFT',
  'REAR_MIDDLE',
  'REAR_RIGHT',
]

const seatWeights: Record<PassengerSeat, number> = {
  FRONT_PASSENGER: 25,
  REAR_LEFT: 25,
  REAR_MIDDLE: 10,
  REAR_RIGHT: 25,
}

function fareValue(fare: string): number {
  const value = Number(fare)
  return Number.isFinite(value) ? value : 0
}

export default function SeatLayout({ manifest, proposedFare }: SeatLayoutProps) {
  const acceptedCount = manifest?.occupants.filter((occupant) => occupant.status === 'ACCEPTED').length ?? 0
  const totalWeight =
    40 + (manifest?.occupants
      .filter((occupant) => occupant.status === 'ACCEPTED' && occupant.seat !== manifest.primarySeat)
      .reduce((sum, occupant) => sum + seatWeights[occupant.seat], 0) ?? 0)

  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-5">
      <h2 className="font-semibold text-slate-950">Passenger seat layout</h2>
      <div className="mt-4 grid grid-cols-2 gap-3">
        {seatDefinitions.map((seat) => {
          const occupant = manifest?.occupants.find((item) => item.seat === seat)
          const occupied = Boolean(occupant)
          const primary = manifest?.primarySeat === seat
          const offered = manifest?.offeredSeats.includes(seat) ?? false
          const acceptedWeight = occupant ? (primary ? 40 : seatWeights[seat]) : seatWeights[seat]
          const normalized = acceptedCount > 0 && fareValue(proposedFare ?? '0') > 0
            ? (fareValue(proposedFare ?? '0') * acceptedWeight / totalWeight).toFixed(2)
            : null

          return (
            <div
              key={seat}
              className={`rounded-xl border p-4 ${occupied ? 'border-orange-300 bg-orange-50' : offered ? 'border-green-300 bg-green-50' : 'border-stone-200 bg-stone-50'}`}
            >
              <div className="font-medium">{seat.replaceAll('_', ' ')}</div>
              <div className="mt-1 text-xs text-slate-600">
                Base weight: {seatWeights[seat]}
              </div>
              {primary && <div className="mt-2 text-xs font-semibold text-orange-900">Primary seat</div>}
              {offered && <div className="mt-2 text-xs font-semibold text-green-800">Offered</div>}
              {occupied && !primary && <div className="mt-2 text-xs font-semibold">Occupied</div>}
              {normalized && (
                <div className="mt-2 text-sm font-semibold">
                  Fare: {normalized}
                </div>
              )}
            </div>
          )
        })}
      </div>
      <div className="mt-4 rounded-xl bg-orange-950 p-4 text-white">
        <div className="text-xs uppercase tracking-wide text-slate-300">Unavailable</div>
        <div className="mt-1 font-semibold">Driver seat</div>
      </div>
    </div>
  )
}
