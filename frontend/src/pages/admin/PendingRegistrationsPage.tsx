import { useEffect, useState } from 'react'
import ErrorState from '../../components/ErrorState'
import LoadingState from '../../components/LoadingState'
import { authApi } from '../../services/api'
import type { ApprovalStatus, UserResponse } from '../../types/auth'

export default function PendingRegistrationsPage() {
  const [users, setUsers] = useState<UserResponse[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const load = async () => {
    setLoading(true)
    setError(null)
    try {
      const response = await authApi.get<UserResponse[]>('/api/auth/admin/pending')
      setUsers(response.data)
    } catch (caught: unknown) {
      setError(caught instanceof Error ? caught.message : 'Could not load pending users')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    void load()
  }, [])

  const decide = async (userId: string, status: ApprovalStatus) => {
    if (status === 'PENDING') return
    try {
      await authApi.patch<UserResponse>(`/api/auth/admin/users/${userId}/approval`, { status })
      await load()
    } catch (caught: unknown) {
      setError(caught instanceof Error ? caught.message : 'Could not update approval')
    }
  }

  if (loading) return <LoadingState label="Loading pending registrations..." />
  if (error) return <ErrorState message={error} />

  return (
    <div>
      <p className="text-sm font-semibold uppercase tracking-[0.16em] text-orange-700">Administration</p>
      <h1 className="mt-1 text-3xl font-bold text-stone-900">Pending approvals</h1>
      <div className="mt-6 space-y-3">
        {users.length === 0 && (
          <p className="rounded-2xl border border-orange-100 bg-white p-6 text-sm text-stone-600">
            No registrations are pending.
          </p>
        )}
        {users.map((pendingUser) => (
          <article key={pendingUser.id} className="rounded-2xl border border-orange-100 bg-white p-5 shadow-sm shadow-orange-950/[0.03]">
            <h2 className="font-semibold text-stone-900">{pendingUser.fullName}</h2>
            <p className="mt-1 text-sm text-stone-600">{pendingUser.email} · {pendingUser.roles.join(', ')}</p>
            {pendingUser.vehicleModel && (
              <p className="mt-2 text-sm">Vehicle: {pendingUser.vehicleModel} ({pendingUser.vehicleRegistrationNumber})</p>
            )}
            <div className="mt-4 flex gap-2">
              <button type="button" onClick={() => void decide(pendingUser.id, 'APPROVED')} className="rounded-xl bg-emerald-700 px-4 py-2 text-sm font-semibold text-white">
                Approve
              </button>
              <button type="button" onClick={() => void decide(pendingUser.id, 'REJECTED')} className="rounded-xl border border-red-200 px-4 py-2 text-sm font-semibold text-red-700">
                Reject
              </button>
            </div>
          </article>
        ))}
      </div>
    </div>
  )
}
