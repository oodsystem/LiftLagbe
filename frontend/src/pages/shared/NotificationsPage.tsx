import { useEffect, useState } from 'react'
import ErrorState from '../../components/ErrorState'
import LoadingState from '../../components/LoadingState'
import { notificationApi } from '../../services/api'
import type { AppNotification } from '../../types/notifications'

export default function NotificationsPage() {
  const [notifications, setNotifications] = useState<AppNotification[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const load = async (showLoading = true, clearError = true) => {
    if (showLoading) setLoading(true)
    if (clearError) setError(null)
    try {
      const response = await notificationApi.get<AppNotification[]>('/api/notifications')
      setNotifications(response.data)
    } catch (caught: unknown) {
      setError(caught instanceof Error ? caught.message : 'Could not load notifications')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load(false, false)
    const intervalId = window.setInterval(() => void load(false, false), 10000)
    return () => window.clearInterval(intervalId)
  }, [])

  const markRead = async (notificationId: string) => {
    try {
      await notificationApi.patch<AppNotification>(`/api/notifications/${notificationId}/read`)
      await load()
    } catch (caught: unknown) {
      setError(caught instanceof Error ? caught.message : 'Could not update notification')
    }
  }

  if (loading) return <LoadingState label="Loading notifications..." />
  if (error) return <ErrorState message={error} />

  return (
    <div>
      <p className="text-sm font-semibold uppercase tracking-[0.16em] text-orange-700">Updates</p>
      <h1 className="mt-1 text-3xl font-bold text-stone-900">Notifications</h1>
      <div className="mt-6 space-y-3">
        {notifications.length === 0 && <LoadingState label="No notifications yet." />}
        {notifications.map((notification) => (
          <article key={notification.id} className={`rounded-2xl border p-5 ${notification.read ? 'border-orange-100 bg-white' : 'border-orange-200 bg-orange-50'}`}>
            <h2 className="font-semibold">{notification.title}</h2>
            <p className="mt-1 text-sm text-stone-600">{notification.message}</p>
            {!notification.read && (
              <button type="button" onClick={() => void markRead(notification.id)} className="mt-3 text-sm font-semibold text-orange-800">
                Mark read
              </button>
            )}
          </article>
        ))}
      </div>
    </div>
  )
}
