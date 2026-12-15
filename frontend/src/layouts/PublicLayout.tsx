import { Link, Outlet } from 'react-router-dom'

export default function PublicLayout() {
  return (
    <div className="min-h-screen">
      <header className="border-b border-orange-100 bg-white/90 shadow-sm shadow-orange-950/[0.03]">
        <nav className="mx-auto flex max-w-6xl items-center justify-between px-6 py-4">
          <Link to="/" className="font-bold text-stone-900">LiftLagbe</Link>
          <div className="flex items-center gap-3 text-sm font-medium text-stone-600 sm:gap-5">
            <Link to="/about" className="transition hover:text-orange-800">About</Link>
            <Link to="/login" className="transition hover:text-orange-800">Login</Link>
            <Link to="/register" className="rounded-xl bg-orange-700 px-4 py-2.5 text-white shadow-sm shadow-orange-900/15 transition hover:bg-orange-800">Register</Link>
          </div>
        </nav>
      </header>
      <main>
        <Outlet />
      </main>
    </div>
  )
}
