import { useEffect, useState } from 'react'
import ErrorState from '../../components/ErrorState'
import LoadingState from '../../components/LoadingState'
import { useAuth } from '../../contexts/AuthContext'
import { paymentApi } from '../../services/api'
import type {
  PassengerPaymentSummary,
  SettlementResponse,
} from '../../types/payments'

function money(value: string, currency: string) {
  return `${Number(value).toLocaleString(undefined, {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })} ${currency}`
}

function StatusPill({ paid, label }: { paid: boolean; label: string }) {
  return (
    <span className={`rounded-full px-3 py-1 text-xs font-semibold ${paid ? 'bg-emerald-50 text-emerald-800' : 'bg-orange-100 text-orange-900'}`}>
      {label}
    </span>
  )
}

function SettlementCard({
  settlement,
  admin = false,
}: {
  settlement: SettlementResponse
  admin?: boolean
}) {
  return (
    <article className="rounded-2xl border border-orange-100 bg-white p-5 shadow-sm shadow-orange-950/[0.03]">
      <header className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <h2 className="font-semibold text-stone-900">Ride {settlement.rideId}</h2>
          {admin && (
            <p className="mt-1 break-all text-xs text-stone-500">
              Driver {settlement.driverId}
            </p>
          )}
        </div>
        <StatusPill
          paid={settlement.settled}
          label={settlement.settled ? 'Passenger fares collected' : 'Passenger balance due'}
        />
      </header>

      <dl className="mt-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        {[
          ['Driver net earnings', money(settlement.driverEarnings, settlement.currency)],
          ['10% commission', money(settlement.platformCommission, settlement.currency)],
          ['Cash collected', money(settlement.totalCollected, settlement.currency)],
          ['Passenger balance', money(settlement.outstandingBalance, settlement.currency)],
        ].map(([label, amount]) => (
          <div key={label} className="rounded-xl bg-orange-50/70 p-3">
            <dt className="text-xs font-medium text-stone-500">{label}</dt>
            <dd className="mt-1 text-sm font-semibold text-stone-900">{amount}</dd>
          </div>
        ))}
      </dl>

      <div className="mt-5">
        <h3 className="text-sm font-semibold text-stone-800">Passenger payments</h3>
        {settlement.payments.length === 0 ? (
          <p className="mt-2 text-sm text-stone-500">No passenger payments recorded.</p>
        ) : (
          <div className="mt-2 divide-y divide-orange-100 rounded-xl border border-orange-100">
            {settlement.payments.map((payment) => (
              <div key={payment.passengerId} className="flex flex-wrap items-center justify-between gap-2 px-3 py-2 text-sm">
                <span className="break-all text-stone-700">
                  {admin ? `Passenger ${payment.passengerId}` : 'Passenger'}
                </span>
                <span className="font-medium text-stone-700">
                  {money(payment.amountPaid, settlement.currency)} · {payment.status}
                  {payment.paymentMethod ? ` · ${payment.paymentMethod}` : ''}
                </span>
              </div>
            ))}
          </div>
        )}
      </div>

    </article>
  )
}

function PassengerPayments() {
  const [payments, setPayments] = useState<PassengerPaymentSummary[]>([])
  const [loading, setLoading] = useState(true)
  const [payingRideId, setPayingRideId] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [reload, setReload] = useState(0)

  useEffect(() => {
    let active = true
    paymentApi.get<PassengerPaymentSummary[]>('/api/payments/passengers/me')
      .then((response) => {
        if (active) setPayments(response.data)
      })
      .catch((caught: unknown) => {
        if (active) setError(caught instanceof Error ? caught.message : 'Could not load payments')
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [reload])

  const payCash = async (rideId: string) => {
    setPayingRideId(rideId)
    setError(null)
    try {
      await paymentApi.post(`/api/payments/settlements/${rideId}/cash`)
    } catch (caught: unknown) {
      setError(caught instanceof Error ? caught.message : 'Could not record cash payment')
      setPayingRideId(null)
      return
    }

    try {
      const response = await paymentApi.get<PassengerPaymentSummary[]>('/api/payments/passengers/me')
      setPayments(response.data)
    } catch (caught: unknown) {
      const detail = caught instanceof Error ? caught.message : 'refresh failed'
      setError(`Cash payment was recorded, but the payment list could not be refreshed: ${detail}`)
    } finally {
      setPayingRideId(null)
    }
  }

  return (
    <section>
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p className="text-sm font-semibold uppercase tracking-[0.16em] text-orange-700">Payments</p>
          <h1 className="mt-1 text-3xl font-bold text-stone-900">Ride payments</h1>
          <p className="mt-2 text-sm text-stone-600">Confirm cash paid to your driver after the ride ends.</p>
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
      {error && <div className="mt-5"><ErrorState message={error} /></div>}
      {loading && <div className="mt-5"><LoadingState label="Loading your payments..." /></div>}
      {!loading && !error && payments.length === 0 && (
        <p className="mt-6 rounded-2xl border border-orange-100 bg-white p-6 text-sm text-stone-600">
          No ride payments yet.
        </p>
      )}
      <div className="mt-5 space-y-3">
        {payments.map((payment) => (
          <article key={payment.rideId} className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-orange-100 bg-white p-5 shadow-sm shadow-orange-950/[0.03]">
            <div>
              <h2 className="font-semibold text-stone-900">Ride {payment.rideId}</h2>
              <p className="mt-1 text-sm text-stone-600">
                Due {payment.amountDue} · {payment.status}
                {payment.paymentMethod ? ` · ${payment.paymentMethod}` : ''}
              </p>
            </div>
            {payment.status !== 'PAID' && payment.status !== 'REFUNDED' && (
              <button
                type="button"
                onClick={() => void payCash(payment.rideId)}
                disabled={payingRideId !== null}
                className="rounded-xl bg-orange-700 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-orange-800 disabled:opacity-60"
              >
                {payingRideId === payment.rideId ? 'Recording…' : 'Confirm cash paid'}
              </button>
            )}
          </article>
        ))}
      </div>
    </section>
  )
}

function SettlementPayments({ admin = false }: { admin?: boolean }) {
  const { token } = useAuth()
  const [settlements, setSettlements] = useState<SettlementResponse[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [reload, setReload] = useState(0)
  const endpoint = admin ? '/api/payments/admin/settlements' : '/api/payments/driver/settlements'

  useEffect(() => {
    if (!token) {
      return
    }

    let active = true
    paymentApi.get<SettlementResponse[]>(endpoint, {
      headers: { Authorization: `Bearer ${token}` },
    })
      .then((response) => {
        if (active) setSettlements(response.data)
      })
      .catch((caught: unknown) => {
        if (active) {
          setError(caught instanceof Error ? caught.message : 'Could not load ride settlements')
        }
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [endpoint, reload, token])

  useEffect(() => {
    const intervalId = window.setInterval(() => {
      setReload((current) => current + 1)
    }, 15000)
    return () => window.clearInterval(intervalId)
  }, [])

  const totalsByCurrency = settlements.reduce<Record<string, { commission: number; driverEarnings: number }>>(
    (totals, settlement) => {
      const total = totals[settlement.currency] ?? { commission: 0, driverEarnings: 0 }
      total.commission += Number(settlement.platformCommission)
      total.driverEarnings += Number(settlement.driverEarnings)
      totals[settlement.currency] = total
      return totals
    },
    {},
  )

  return (
    <section>
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p className="text-sm font-semibold uppercase tracking-[0.16em] text-orange-700">Payments</p>
          <h1 className="mt-1 text-3xl font-bold text-stone-900">
            {admin ? 'Ride income overview' : 'Your ride earnings'}
          </h1>
          <p className="mt-2 text-sm text-stone-600">
            {admin
              ? 'Review each ride’s 10% commission and driver earnings. Commission is reported here but is not collected by the app.'
              : 'Review your net earnings from completed rides. The 10% commission is shown for reporting only.'}
          </p>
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

      {Object.entries(totalsByCurrency).length > 0 && (
        <div className="mt-5 grid gap-3 sm:grid-cols-2">
          {Object.entries(totalsByCurrency).map(([currency, total]) => (
            <div key={currency} className="rounded-2xl border border-orange-100 bg-orange-50 p-4">
              <p className="text-xs font-semibold uppercase tracking-wide text-orange-800">
                {admin ? `${currency} commission receivable` : `${currency} net earnings`}
              </p>
              <p className="mt-2 text-lg font-bold text-stone-900">
                {money(String(admin ? total.commission : total.driverEarnings), currency)}
              </p>
              <p className="mt-1 text-sm text-stone-600">
                {admin ? 'Driver net earnings' : '10% platform commission'}: {money(
                  String(admin ? total.driverEarnings : total.commission),
                  currency,
                )}
              </p>
            </div>
          ))}
        </div>
      )}

      {error && <div className="mt-5"><ErrorState message={error} /></div>}
      {loading && <div className="mt-5"><LoadingState label="Loading payment records..." /></div>}
      {!loading && !error && settlements.length === 0 && (
        <p className="mt-6 rounded-2xl border border-orange-100 bg-white p-6 text-sm text-stone-600">
          No completed ride settlements yet.
        </p>
      )}
      <div className="mt-5 space-y-4">
        {settlements.map((settlement) => (
          <SettlementCard
            key={settlement.rideId}
            settlement={settlement}
            admin={admin}
          />
        ))}
      </div>
    </section>
  )
}

export default function PaymentsPage() {
  const { user } = useAuth()

  if (user?.roles.includes('ADMIN')) return <SettlementPayments admin />
  if (user?.roles.includes('DRIVER')) return <SettlementPayments />
  return <PassengerPayments />
}
