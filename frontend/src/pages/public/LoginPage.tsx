import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import ErrorState from '../../components/ErrorState'
import { useAuth } from '../../contexts/AuthContext'

export default function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError(null)
    setSubmitting(true)
    try {
      const user = await login({ email, password })
      const role = user.roles[0]
      navigate(role === 'ADMIN' ? '/admin' : role === 'DRIVER' ? '/driver' : '/passenger')
    } catch (caught: unknown) {
      setError(caught instanceof Error ? caught.message : 'Login failed')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <section className="mx-auto max-w-md px-6 py-16">
      <div className="rounded-3xl border border-orange-100 bg-white p-7 shadow-xl shadow-orange-950/[0.05] md:p-9">
      <p className="text-sm font-semibold uppercase tracking-[0.16em] text-orange-700">Welcome back</p>
      <h1 className="mt-1 text-3xl font-bold text-stone-900">Sign in</h1>
      {error && <div className="mt-5"><ErrorState message={error} /></div>}
      <form onSubmit={submit} className="mt-6 space-y-4">
        <label className="block text-sm font-medium">
          Email
          <input type="email" required value={email} onChange={(event) => setEmail(event.target.value)}
            className="mt-2 w-full rounded-xl border border-orange-200 px-3 py-2.5 outline-none focus:border-orange-500 focus:ring-4 focus:ring-orange-100" />
        </label>
        <label className="block text-sm font-medium">
          Password
          <input type="password" required value={password} onChange={(event) => setPassword(event.target.value)}
            className="mt-2 w-full rounded-xl border border-orange-200 px-3 py-2.5 outline-none focus:border-orange-500 focus:ring-4 focus:ring-orange-100" />
        </label>
        <button disabled={submitting} type="submit" className="w-full rounded-xl bg-orange-700 px-4 py-3 font-semibold text-white transition hover:bg-orange-800 disabled:opacity-60">
          {submitting ? 'Signing in...' : 'Sign in'}
        </button>
      </form>
      </div>
    </section>
  )
}
