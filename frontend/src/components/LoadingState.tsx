export default function LoadingState({ label = 'Loading...' }: { label?: string }) {
  return (
    <div className="rounded-2xl border border-orange-100 bg-white p-6 text-sm text-stone-600 shadow-sm shadow-orange-950/[0.03]">
      {label}
    </div>
  )
}
