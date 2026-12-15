export type UserRole = 'PASSENGER' | 'DRIVER' | 'ADMIN'
export type ApprovalStatus = 'PENDING' | 'APPROVED' | 'REJECTED'
export type Gender = 'MALE' | 'FEMALE' | 'OTHER'

export interface UserResponse {
  id: string
  fullName: string
  maskedNid: string
  email: string
  gender: Gender
  approvalStatus: ApprovalStatus
  blocked: boolean
  roles: UserRole[]
  vehicleModel: string | null
  vehicleRegistrationNumber: string | null
  vehicleDetails: string | null
}

export interface AuthResponse {
  accessToken: string | null
  refreshToken: string | null
  user: UserResponse
}

export interface LoginRequest {
  email: string
  password: string
}

export interface RegistrationRequest {
  fullName: string
  nid: string
  email: string
  gender: Gender
  password: string
  requestedRoles: UserRole[]
  vehicleModel?: string
  vehicleRegistrationNumber?: string
  vehicleDetails?: string
}
