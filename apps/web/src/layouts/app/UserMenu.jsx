import { ChevronDown, LogOut, Settings, User } from 'lucide-react'
import { useEffect, useId, useRef, useState } from 'react'
import { useLocation, useNavigate } from 'react-router'
import Avatar from '../../components/ui/Avatar.jsx'
import { useAuth } from '../../features/auth/hooks/useAuth.js'
import { roleLabel } from '../../features/auth/utils/roles.js'
import { initials } from '../../lib/format.js'

const LINKS = [
  { to: '/conta', label: 'Minha conta', Icon: User },
  { to: '/configuracoes', label: 'Configurações', Icon: Settings },
]

export default function UserMenu() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const { pathname } = useLocation()
  const [open, setOpen] = useState(false)
  const containerRef = useRef(null)
  const triggerRef = useRef(null)
  const menuRef = useRef(null)
  const menuId = useId()

  const name = user?.name ?? ''
  const role = roleLabel(user?.role)

  useEffect(() => {
    if (!open) return undefined
    menuRef.current?.querySelector('[role="menuitem"]')?.focus()

    const handlePointerDown = (event) => {
      if (!containerRef.current?.contains(event.target)) setOpen(false)
    }
    document.addEventListener('mousedown', handlePointerDown)
    return () => document.removeEventListener('mousedown', handlePointerDown)
  }, [open])

  const close = ({ restoreFocus = false } = {}) => {
    setOpen(false)
    if (restoreFocus) triggerRef.current?.focus()
  }

  const handleMenuKeyDown = (event) => {
    const items = [...menuRef.current.querySelectorAll('[role="menuitem"]')]
    const index = items.indexOf(document.activeElement)
    const moves = {
      ArrowDown: (index + 1) % items.length,
      ArrowUp: (index - 1 + items.length) % items.length,
      Home: 0,
      End: items.length - 1,
    }

    if (event.key === 'Escape') {
      event.preventDefault()
      close({ restoreFocus: true })
    } else if (event.key === 'Tab') {
      close()
    } else if (event.key in moves) {
      event.preventDefault()
      items[moves[event.key]]?.focus()
    }
  }

  const go = (to) => {
    close()
    navigate(to, { state: { focusMain: true } })
  }

  const itemClass = (active) =>
    `flex h-11 w-full items-center gap-2.5 rounded-xl px-3 text-left text-sm font-medium text-ink hover:bg-chip ${
      active ? 'bg-chip' : ''
    }`

  return (
    <div ref={containerRef} className="relative">
      <button
        ref={triggerRef}
        type="button"
        onClick={() => setOpen((current) => !current)}
        aria-haspopup="menu"
        aria-expanded={open}
        aria-controls={open ? menuId : undefined}
        className={`flex items-center gap-2.5 rounded-full py-1 pr-2.5 pl-1 text-left text-ink transition-colors hover:bg-chip ${
          open ? 'bg-chip' : 'bg-card'
        }`}
      >
        <span className="sr-only">Menu do usuário:</span>
        <Avatar initials={initials(name)} />
        <span className="flex min-w-0 flex-col pr-2 max-desktop:sr-only">
          <span className="max-w-40 truncate text-[13px] leading-4 font-semibold">{name}</span>
          <span className="text-[11px] leading-3.5 text-ink-muted">{role}</span>
        </span>
        <ChevronDown
          size={16}
          aria-hidden="true"
          className={`shrink-0 transition-transform ${open ? 'rotate-180' : ''}`}
        />
      </button>
      {open && (
        <div className="absolute top-[calc(100%+8px)] right-0 z-26 box-border flex min-w-57.5 flex-col rounded-2xl bg-card p-1.5 shadow-overlay">
          <div className="mb-1 flex flex-col border-b border-line px-3 pt-2.5 pb-2">
            <span className="max-w-60 truncate text-sm font-semibold">{name}</span>
            <span className="text-xs text-ink-muted">{role}</span>
          </div>
          <div
            ref={menuRef}
            id={menuId}
            role="menu"
            aria-label="Menu do usuário"
            onKeyDown={handleMenuKeyDown}
            className="flex flex-col gap-0.5"
          >
            {LINKS.map(({ to, label, Icon }) => {
              const active = pathname === to
              return (
                <button
                  key={to}
                  type="button"
                  role="menuitem"
                  tabIndex={-1}
                  aria-current={active ? 'page' : undefined}
                  onClick={() => go(to)}
                  className={itemClass(active)}
                >
                  <Icon size={18} aria-hidden="true" />
                  {label}
                </button>
              )
            })}
            <button
              type="button"
              role="menuitem"
              tabIndex={-1}
              onClick={() => {
                close()
                logout()
              }}
              className={itemClass(false)}
            >
              <LogOut size={18} aria-hidden="true" />
              Sair
            </button>
          </div>
        </div>
      )}
    </div>
  )
}
