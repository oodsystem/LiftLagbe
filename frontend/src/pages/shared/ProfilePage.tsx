import { useAuth } from '../../contexts/AuthContext'

export default function ProfilePage() {
  const { user } = useAuth()
  return (
    <div>
      <p className="text-sm font-semibold uppercase tracking-[0.16em] text-orange-700">Account</p>
      <h1 className="mt-1 text-3xl font-bold text-stone-900">Profile</h1>
      <dl className="mt-6 max-w-xl divide-y divide-orange-100 rounded-2xl border border-orange-100 bg-white shadow-sm shadow-orange-950/[0.03]">
        {[
          ['Name', user?.fullName],
          ['Email', user?.email],
          ['National ID', user?.maskedNid],
          ['Approval', user?.approvalStatus],
          ['Roles', user?.roles.join(', ')],
          ['Vehicle', user?.vehicleModel],
          ['Registration', user?.vehicleRegistrationNumber],
        ].map(([label, value]) => (
          <div key={label} className="grid grid-cols-3 gap-3 px-5 py-4">
            <dt className="text-sm font-medium text-stone-500">{label}</dt>
            <dd className="col-span-2 text-sm text-stone-900">{value ?? 'Not provided'}</dd>
          </div>
        ))}
      </dl>
    </div>
  )
}
