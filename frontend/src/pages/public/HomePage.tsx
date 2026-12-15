import { Link } from 'react-router-dom'

export default function HomePage() {
  return (
    <section className="mx-auto max-w-6xl px-6 py-16 md:py-24">
      <div className="max-w-4xl rounded-[2rem] border border-orange-100 bg-gradient-to-br from-orange-100 via-white to-amber-50 p-8 shadow-xl shadow-orange-950/[0.05] md:p-14">
        <p className="font-semibold text-orange-800">Gari jacche? Lift lagbe?</p>
        <h1 className="mt-3 text-4xl font-bold tracking-tight text-stone-950 md:text-6xl">
          Share your ride, split your fare.
        </h1>
        <p className="mt-6 max-w-2xl text-lg leading-8 text-stone-600">
          Request rides, share seats, and travel together with a clear passenger manifest and exact fare allocation.
        </p>
        <div className="mt-8 flex gap-3">
          <Link to="/register" className="rounded-xl bg-orange-700 px-5 py-3 font-semibold text-white shadow-lg shadow-orange-900/15 transition hover:bg-orange-800">
            Create account
          </Link>
          <Link to="/login" className="rounded-xl border border-orange-200 bg-white px-5 py-3 font-semibold text-stone-800 transition hover:bg-orange-50">
            Sign in
          </Link>
        </div>
      </div>
    </section>
  )
}
