import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'

export default function DashboardLayout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const role = user?.roles[0]

  const links: Array<[string, string]> = role === 'PASSENGER'
    ? [
        ['/passenger', 'Home'],
        ['/passenger/create-ride', 'Request a ride'],
        ['/rides', 'My rides'],
        ['/passenger/sharing', 'Seat sharing'],
        ['/payments', 'Payments'],
      ]
    : role === 'DRIVER'
      ? [
          ['/driver', 'Home'],
          ['/driver/available', 'Available rides'],
          ['/rides', 'Ride history'],
          ['/payments', 'Payments'],
        ]
      : [
          ['/admin', 'Overview'],
          ['/rides', 'All rides'],
          ['/admin/users', 'User management'],
          ['/admin/pending', 'Pending approvals'],
          ['/payments', 'Payments'],
        ]

  const signOut = () => {
    logout()
    navigate('/login')
  }

  return (
    <div className="min-h-screen bg-[#fff9f3] text-stone-900 lg:grid lg:grid-cols-[260px_minmax(0,1fr)]">
      <aside className="border-b border-orange-100 bg-white/90 p-4 lg:min-h-screen lg:border-b-0 lg:border-r lg:px-5 lg:py-7">
        <Link to="/" className="inline-flex items-center gap-3 px-2 text-lg font-bold text-stone-900">
          <span className="grid size-10 place-items-center rounded-2xl bg-orange-700 text-sm font-black text-white shadow-sm shadow-orange-900/20">
            LL
          </span>
          LiftLagbe
        </Link>
        <p className="mt-8 px-3 text-xs font-semibold uppercase tracking-[0.16em] text-stone-400">Workspace</p>
        <nav className="mt-3 flex flex-wrap gap-2 lg:flex-col">
          {links.map(([path, label]) => (
            <NavLink
              key={path}
              to={path}
              end={path === '/passenger' || path === '/driver' || path === '/admin'}
              className={({ isActive }) => `rounded-xl px-3.5 py-2.5 text-sm font-medium transition ${
                isActive
                  ? 'bg-orange-100 text-orange-950'
                  : 'text-stone-600 hover:bg-orange-50 hover:text-orange-900'
              }`}
            >
              {label}
            </NavLink>
          ))}
        </nav>
      </aside>
      <div className="min-w-0">
        <header className="sticky top-0 z-10 flex flex-wrap items-center justify-between gap-3 border-b border-orange-100 bg-[#fff9f3]/90 px-5 py-3 backdrop-blur md:px-8">
          <div className="min-w-0">
            <p className="text-xs font-semibold uppercase tracking-[0.14em] text-orange-700">
              {role ? `${role.toLowerCase()} workspace` : 'LiftLagbe'}
            </p>
            <p className="truncate text-sm font-semibold text-stone-800">{user?.fullName}</p>
          </div>
          <div className="flex items-center gap-2">
            <Link to="/notifications" className="rounded-xl px-3 py-2 text-sm font-medium text-stone-600 hover:bg-orange-100 hover:text-orange-900">
              Notifications
            </Link>
            <Link to="/profile" className="rounded-xl px-3 py-2 text-sm font-medium text-stone-600 hover:bg-orange-100 hover:text-orange-900">
              Profile
            </Link>
            <button type="button" onClick={signOut} className="rounded-xl border border-orange-200 bg-white px-3 py-2 text-sm font-semibold text-orange-900 transition hover:bg-orange-50">
              Sign out
            </button>
          </div>
        </header>
        <main className="mx-auto w-full max-w-[1440px] p-5 md:p-8 lg:p-10">
          <Outlet />
        </main>
      </div>
    </div>
  )
}
