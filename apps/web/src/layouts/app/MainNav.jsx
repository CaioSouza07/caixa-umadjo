import { ChartColumn, LayoutDashboard, Plus, ReceiptText, Store, Table2 } from 'lucide-react'
import { NavLink, useLocation, useSearchParams } from 'react-router'
import { useCanteenDialogs } from '../../features/cantina/hooks/useCanteenDialogs.js'
import { NEW_ACTION_LABELS, newActionFor } from '../../features/cantina/utils/canteenRoutes.js'
import { usePeriod } from '../../features/period/hooks/usePeriod.js'
import { REPORT_PATH, reportLink } from '../../features/report/utils/report.js'
import { useTransactionFormModal } from '../../features/transactions/hooks/useTransactionFormModal.js'

const LINKS_BEFORE = [
  { to: '/', label: 'Painel', Icon: LayoutDashboard },
  { to: '/extrato', label: 'Extrato', Icon: ReceiptText },
]

const LINKS_AFTER = [
  { to: '/tabelas', label: 'Tabelas', Icon: Table2 },
  { to: '/cantina', label: 'Cantina', Icon: Store },
  { to: REPORT_PATH, label: 'Relatório', Icon: ChartColumn, hideOnMobile: true },
]

const itemBase =
  'flex h-14 w-16 flex-col items-center justify-center gap-0.5 rounded-2xl transition-colors desktop:h-13 desktop:w-15'

function NavItem({ to, link, label, Icon, hideOnMobile }) {
  return (
    <NavLink
      to={link ?? to}
      end={to === '/'}
      className={({ isActive }) =>
        `${itemBase} ${isActive ? 'bg-brand text-on-brand' : 'text-ink hover:bg-chip'} ${
          hideOnMobile ? 'max-desktop:hidden' : ''
        }`
      }
    >
      <Icon size={20} aria-hidden="true" />
      <span className="text-[10px] leading-3 font-semibold">{label}</span>
    </NavLink>
  )
}

export default function MainNav() {
  const { openNewTransaction } = useTransactionFormModal()
  const { openNewCanteen, openAddFiado, currentCanteen } = useCanteenDialogs()
  const { period } = usePeriod()
  const { pathname } = useLocation()
  const [searchParams] = useSearchParams()
  const newAction = newActionFor(pathname, searchParams, currentCanteen)
  const newLabel = NEW_ACTION_LABELS[newAction]

  const openNew = () => {
    if (newAction === 'canteen') openNewCanteen()
    else if (newAction === 'fiado') openAddFiado(currentCanteen)
    else openNewTransaction()
  }

  return (
    <nav
      aria-label="Menu principal"
      className="z-20 box-border flex bg-card max-desktop:fixed max-desktop:inset-x-0 max-desktop:bottom-0 max-desktop:items-end max-desktop:justify-around max-desktop:rounded-t-3xl max-desktop:px-2 max-desktop:pt-2 max-desktop:pb-[calc(10px+env(safe-area-inset-bottom))] max-desktop:shadow-nav print:hidden desktop:flex-col desktop:items-center desktop:gap-1 desktop:self-start desktop:rounded-3xl desktop:p-2"
    >
      {LINKS_BEFORE.map((link) => (
        <NavItem key={link.to} {...link} />
      ))}
      <button
        type="button"
        onClick={openNew}
        aria-label={newLabel}
        title={newLabel}
        className="flex shrink-0 flex-col items-center justify-center gap-0.5 transition hover:opacity-85 active:scale-[0.98] max-desktop:-mt-[30px] max-desktop:self-start max-desktop:size-15 max-desktop:rounded-full max-desktop:bg-brand max-desktop:text-on-brand max-desktop:shadow-fab desktop:h-13 desktop:w-15 desktop:rounded-2xl desktop:bg-chip desktop:text-ink"
      >
        <Plus size={22} aria-hidden="true" />
        <span className="text-[10px] leading-3 font-semibold max-desktop:hidden">Novo</span>
      </button>
      {LINKS_AFTER.map((link) => (
        <NavItem
          key={link.to}
          {...link}
          link={link.to === REPORT_PATH ? reportLink(period) : undefined}
        />
      ))}
    </nav>
  )
}
