import { ChevronRight } from 'lucide-react'
import { Link } from 'react-router'

export default function Breadcrumb({ items, children }) {
  return (
    <div className="flex min-w-0 flex-wrap items-center gap-x-2 gap-y-1">
      <nav aria-label="Você está em">
        <ol className="m-0 flex list-none items-center gap-2 p-0">
          {items.map(({ label, to }, index) => (
            <li
              key={to}
              className={`flex items-center gap-2 ${index < items.length - 1 ? 'max-desktop:hidden' : ''}`}
            >
              <Link
                to={to}
                className="text-sm font-medium text-ink-muted no-underline hover:text-ink max-desktop:inline-flex max-desktop:min-h-11 max-desktop:items-center"
              >
                {label}
              </Link>
              <ChevronRight size={16} className="text-ink-muted" aria-hidden="true" />
            </li>
          ))}
        </ol>
      </nav>
      {children}
    </div>
  )
}
