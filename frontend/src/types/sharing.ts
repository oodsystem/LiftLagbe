export type PassengerSeat =
  | 'FRONT_PASSENGER'
  | 'REAR_LEFT'
  | 'REAR_MIDDLE'
  | 'REAR_RIGHT'

export type SharingStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED' | 'CANCELLED' | 'COMPLETED'

export interface ManifestResponse {
  rideId: string
  primaryPassengerId: string
  primarySeat: PassengerSeat | null
  sharingEnabled: boolean
  offeredSeats: PassengerSeat[]
  occupants: SeatOccupant[]
}

export interface SeatOccupant {
  passengerId: string
  seat: PassengerSeat
  status: SharingStatus
}

export interface SharingRequestResponse {
  id: string
  rideId: string
  passengerId: string
  seat: PassengerSeat
  status: SharingStatus
}
