import { CircleAlert } from 'lucide-react'

export default function Alert({ children, action, className = '' }) {
  if (!children) return null

  return (
    <div
      role="alert"
      className={`flex flex-wrap items-start gap-2 rounded-field border border-danger bg-danger-soft px-3.5 py-3 text-[13px] font-semibold text-danger ${className}`}
    >
      <CircleAlert size={18} className="mt-px shrink-0" aria-hidden="true" />
      <span className="min-w-0 flex-1">{children}</span>
      {action && <div className="ml-auto shrink-0 self-center">{action}</div>}
    </div>
  )
}
