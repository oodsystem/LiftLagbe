import { useEffect, useMemo, useState } from 'react'
import ErrorState from '../../components/ErrorState'
import LoadingState from '../../components/LoadingState'
import { useAuth } from '../../contexts/AuthContext'
import { authApi } from '../../services/api'
import type { UserResponse } from '../../types/auth'

export default function ApprovedUsersPage() {
  const { user: currentUser } = useAuth()
  const [users, setUsers] = useState<UserResponse[]>([])
  const [query, setQuery] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [updatingUserId, setUpdatingUserId] = useState<string | null>(null)
  const [reload, setReload] = useState(0)

  useEffect(() => {
    let active = true
    authApi.get<UserResponse[]>('/api/auth/admin/users')
      .then((response) => {
        if (active) setUsers(response.data)
      })
      .catch((caught: unknown) => {
        if (active) setError(caught instanceof Error ? caught.message : 'Could not load users')
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [reload])

  const filteredUsers = useMemo(() => {
    const search = query.trim().toLowerCase()
    if (!search) return users
    return users.filter((user) =>
      [user.fullName, user.email, user.id, ...user.roles].some((value) =>
        value.toLowerCase().includes(search),
      ),
    )
  }, [query, users])

  const toggleBlocked = async (target: UserResponse) => {
    setUpdatingUserId(target.id)
    setError(null)
    try {
      const action = target.blocked ? 'unblock' : 'block'
      const response = await authApi.patch<UserResponse>(`/api/auth/admin/users/${target.id}/${action}`)
      setUsers((current) => current.map((user) => user.id === target.id ? response.data : user))
    } catch (caught: unknown) {
      setError(caught instanceof Error ? caught.message : 'Could not update account access')
    } finally {
      setUpdatingUserId(null)
    }
  }

  return (
    <section>
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p className="text-sm font-semibold uppercase tracking-[0.16em] text-orange-700">Administration</p>
          <h1 className="mt-1 text-3xl font-bold text-stone-900">User management</h1>
          <p className="mt-2 text-sm text-stone-600">Review user accounts and block or restore access.</p>
        </div>
        <button
          type="button"
          onClick={() => {
            setLoading(true)
            setError(null)
            setReload((current) => current + 1)
          }}
          className="rounded-xl border border-orange-200 bg-white px-4 py-2 text-sm font-semibold text-orange-900 hover:bg-orange-50"
        >
          Refresh
        </button>
      </div>

      <label className="mt-5 block max-w-lg">
        <span className="sr-only">Search users</span>
        <input
          value={query}
          onChange={(event) => setQuery(event.target.value)}
          placeholder="Search name, email, role, or user ID"
          className="w-full rounded-xl border border-orange-200 bg-white px-4 py-3 text-sm shadow-sm outline-none transition focus:border-orange-400 focus:ring-4 focus:ring-orange-100"
        />
      </label>

      {error && <div className="mt-5"><ErrorState message={error} /></div>}
      {loading && <div className="mt-5"><LoadingState label="Loading users..." /></div>}
      {!loading && !error && filteredUsers.length === 0 && (
        <p className="mt-5 rounded-2xl border border-orange-100 bg-white p-6 text-sm text-stone-600">
          {users.length === 0 ? 'No users yet.' : 'No users match your search.'}
        </p>
      )}
      <div className="mt-5 grid gap-4 md:grid-cols-2">
        {filteredUsers.map((account) => (
          <article key={account.id} className="rounded-2xl border border-orange-100 bg-white p-5 shadow-sm shadow-orange-950/[0.03]">
            <header className="flex items-start justify-between gap-3">
              <div>
                <h2 className="font-semibold text-stone-900">{account.fullName}</h2>
                <p className="mt-1 break-all text-sm text-stone-600">{account.email}</p>
              </div>
              <span className={`rounded-full px-3 py-1 text-xs font-semibold ${
                account.blocked
                  ? 'bg-red-50 text-red-800'
                  : account.approvalStatus === 'APPROVED'
                    ? 'bg-emerald-50 text-emerald-800'
                    : 'bg-stone-100 text-stone-700'
              }`}>
                {account.blocked ? 'Blocked' : account.approvalStatus}
              </span>
            </header>
            <div className="mt-4 flex flex-wrap gap-2">
              {account.roles.map((role) => (
                <span key={role} className="rounded-full bg-orange-100 px-3 py-1 text-xs font-semibold text-orange-900">
                  {role}
                </span>
              ))}
            </div>
            <p className="mt-3 break-all text-xs text-stone-500">User ID: {account.id}</p>
            <p className="mt-2 text-sm text-stone-600">
              {account.gender} · Masked ID {account.maskedNid}
            </p>
            {account.vehicleModel && (
              <p className="mt-3 text-sm text-stone-700">
                {account.vehicleModel} · {account.vehicleRegistrationNumber}
                {account.vehicleDetails ? ` · ${account.vehicleDetails}` : ''}
              </p>
            )}
            <button
              type="button"
              onClick={() => void toggleBlocked(account)}
              disabled={account.id === currentUser?.id || updatingUserId === account.id}
              className={`mt-4 rounded-xl px-4 py-2 text-sm font-semibold transition disabled:cursor-not-allowed disabled:opacity-50 ${
                account.blocked
                  ? 'border border-emerald-200 bg-emerald-50 text-emerald-900 hover:bg-emerald-100'
                  : 'border border-red-200 bg-red-50 text-red-800 hover:bg-red-100'
              }`}
            >
              {updatingUserId === account.id
                ? 'Updating…'
                : account.blocked ? 'Unblock user' : 'Block user'}
            </button>
          </article>
        ))}
      </div>
    </section>
  )
}
