import { Link } from 'react-router'

const variants = {
  outline: 'border border-line bg-card',
  filled: 'bg-chip',
}

export default function PanelLink({ to, variant = 'outline', children }) {
  return (
    <Link
      to={to}
      className={`inline-flex h-8 shrink-0 items-center rounded-full px-3 text-xs text-ink no-underline hover:opacity-85 max-desktop:min-h-11 ${variants[variant]}`}
    >
      {children}
    </Link>
  )
}
