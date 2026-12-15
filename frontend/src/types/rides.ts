export type RideStatus =
  | 'REQUESTED'
  | 'ACCEPTED'
  | 'SHARING_OPEN'
  | 'IN_PROGRESS'
  | 'COMPLETED'
  | 'CANCELLED'
  | 'REJECTED'

export interface RideResponse {
  id: string
  passengerId: string
  driverId: string | null
  pickup: string
  destination: string
  departureTime: string
  proposedFare: string
  status: RideStatus
}

export interface CreateRideRequest {
  pickup: string
  destination: string
  departureTime: string
  proposedFare: string
}

export type DriverAvailabilityStatus = 'ACTIVE' | 'BUSY' | 'INACTIVE'

export interface DriverAvailabilityResponse {
  driverId: string
  status: DriverAvailabilityStatus
}
