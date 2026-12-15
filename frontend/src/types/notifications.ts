export type NotificationType =
  | 'REGISTRATION_SUBMITTED'
  | 'REGISTRATION_APPROVED'
  | 'REGISTRATION_REJECTED'
  | 'RIDE_REQUEST_CREATED'
  | 'RIDE_ACCEPTED'
  | 'RIDE_REJECTED'
  | 'RIDE_STARTED'
  | 'RIDE_COMPLETED'
  | 'SHARING_REQUEST_RECEIVED'
  | 'SHARING_REQUEST_ACCEPTED'
  | 'SHARING_REQUEST_REJECTED'
  | 'PAYMENT_SUCCESSFUL'
  | 'PAYMENT_FAILED'

export interface AppNotification {
  id: string
  recipientUserId: string
  title: string
  message: string
  type: NotificationType
  read: boolean
  createdAt: string
}
