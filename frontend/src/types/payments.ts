export type PaymentStatus = 'PENDING' | 'PAID' | 'FAILED' | 'REFUNDED'
export type PaymentMethod = 'CASH' | 'SIMULATED' | null

export interface PassengerPayment {
  passengerId: string
  amountDue: string
  amountPaid: string
  status: PaymentStatus
  paymentMethod: PaymentMethod
}

export interface SettlementResponse {
  rideId: string
  driverId: string
  currency: string
  originalFare: string
  totalDue: string
  totalCollected: string
  outstandingBalance: string
  platformCommission: string
  driverEarnings: string
  settled: boolean
  frozen: boolean
  payments: PassengerPayment[]
}

export interface PassengerPaymentSummary {
  rideId: string
  amountDue: string
  status: PaymentStatus
  paymentMethod: PaymentMethod
}

