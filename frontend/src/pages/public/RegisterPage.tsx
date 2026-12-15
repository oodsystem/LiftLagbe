import { useState, type FormEvent } from 'react'
import ErrorState from '../../components/ErrorState'
import { useAuth } from '../../contexts/AuthContext'
import type { Gender, UserRole } from '../../types/auth'

export default function RegisterPage() {
  const { register } = useAuth()
  const [fullName, setFullName] = useState('')
  const [nid, setNid] = useState('')
  const [email, setEmail] = useState('')
  const [gender, setGender] = useState<Gender>('OTHER')
  const [password, setPassword] = useState('')
  const [role, setRole] = useState<UserRole>('PASSENGER')
  const [vehicleModel, setVehicleModel] = useState('')
  const [vehicleRegistrationNumber, setVehicleRegistrationNumber] = useState('')
  const [message, setMessage] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)

  const updateGender = (value: string) => {
    if (value === 'MALE' || value === 'FEMALE' || value === 'OTHER') {
      setGender(value)
    }
  }

  const updateRole = (value: string) => {
    if (value === 'PASSENGER' || value === 'DRIVER') {
      setRole(value)
    }
  }

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError(null)
    setMessage(null)
    try {
      await register({
        fullName,
        nid,
        email,
        gender,
        password,
        requestedRoles: [role],
        vehicleModel: role === 'DRIVER' ? vehicleModel : undefined,
        vehicleRegistrationNumber: role === 'DRIVER' ? vehicleRegistrationNumber : undefined,
      })
      setMessage('Registration submitted. An administrator must approve the account before login.')
    } catch (caught: unknown) {
      setError(caught instanceof Error ? caught.message : 'Registration failed')
    }
  }

  return (
    <section className="mx-auto max-w-2xl px-6 py-12">
      <div className="rounded-3xl border border-orange-100 bg-white p-7 shadow-xl shadow-orange-950/[0.05] md:p-9">
      <p className="text-sm font-semibold uppercase tracking-[0.16em] text-orange-700">Get started</p>
      <h1 className="mt-1 text-3xl font-bold text-stone-900">Create an account</h1>
      {error && <div className="mt-5"><ErrorState message={error} /></div>}
      {message && <div className="mt-5 rounded-xl border border-green-200 bg-green-50 p-4 text-sm text-green-700">{message}</div>}
      <form onSubmit={submit} className="mt-6 grid gap-4 sm:grid-cols-2">
        <label className="text-sm font-medium sm:col-span-2">Full name
          <input required value={fullName} onChange={(event) => setFullName(event.target.value)} className="mt-2 w-full rounded-xl border border-orange-200 px-3 py-2.5 outline-none focus:border-orange-500 focus:ring-4 focus:ring-orange-100" />
        </label>
        <label className="text-sm font-medium">National ID
          <input required value={nid} onChange={(event) => setNid(event.target.value)} className="mt-2 w-full rounded-xl border border-orange-200 px-3 py-2.5 outline-none focus:border-orange-500 focus:ring-4 focus:ring-orange-100" />
        </label>
        <label className="text-sm font-medium">Email
          <input required type="email" value={email} onChange={(event) => setEmail(event.target.value)} className="mt-2 w-full rounded-xl border border-orange-200 px-3 py-2.5 outline-none focus:border-orange-500 focus:ring-4 focus:ring-orange-100" />
        </label>
        <label className="text-sm font-medium">Gender
          <select value={gender} onChange={(event) => updateGender(event.target.value)} className="mt-2 w-full rounded-xl border border-orange-200 px-3 py-2.5 outline-none focus:border-orange-500 focus:ring-4 focus:ring-orange-100">
            <option value="MALE">Male</option>
            <option value="FEMALE">Female</option>
            <option value="OTHER">Other</option>
          </select>
        </label>
        <label className="text-sm font-medium">Requested role
          <select value={role} onChange={(event) => updateRole(event.target.value)} className="mt-2 w-full rounded-xl border border-orange-200 px-3 py-2.5 outline-none focus:border-orange-500 focus:ring-4 focus:ring-orange-100">
            <option value="PASSENGER">Passenger</option>
            <option value="DRIVER">Driver</option>
          </select>
        </label>
        <label className="text-sm font-medium sm:col-span-2">Password
          <input required minLength={12} type="password" value={password} onChange={(event) => setPassword(event.target.value)} className="mt-2 w-full rounded-xl border border-orange-200 px-3 py-2.5 outline-none focus:border-orange-500 focus:ring-4 focus:ring-orange-100" />
        </label>
        {role === 'DRIVER' && (
          <>
            <label className="text-sm font-medium">Vehicle model
              <input required value={vehicleModel} onChange={(event) => setVehicleModel(event.target.value)} className="mt-2 w-full rounded-xl border border-orange-200 px-3 py-2.5 outline-none focus:border-orange-500 focus:ring-4 focus:ring-orange-100" />
            </label>
            <label className="text-sm font-medium">Registration number
              <input required value={vehicleRegistrationNumber} onChange={(event) => setVehicleRegistrationNumber(event.target.value)} className="mt-2 w-full rounded-xl border border-orange-200 px-3 py-2.5 outline-none focus:border-orange-500 focus:ring-4 focus:ring-orange-100" />
            </label>
          </>
        )}
        <button type="submit" className="rounded-xl bg-orange-700 px-4 py-3 font-semibold text-white transition hover:bg-orange-800 sm:col-span-2">Submit registration</button>
      </form>
      </div>
    </section>
  )
}
