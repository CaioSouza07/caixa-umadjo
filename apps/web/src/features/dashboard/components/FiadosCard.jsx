import Avatar from '../../../components/ui/Avatar.jsx'
import Skeleton from '../../../components/ui/Skeleton.jsx'
import { formatBRL, initials } from '../../../lib/format.js'
import { topDebtors } from '../../cantina/utils/canteen.js'
import { FIADOS_TAB_LINK } from '../../cantina/utils/canteenRoutes.js'
import Panel from './Panel.jsx'
import PanelLink from './PanelLink.jsx'

const TOP_LIMIT = 3

function DebtorsPlaceholder() {
  return (
    <ul className="m-0 flex list-none flex-col gap-1.5 p-0">
      {Array.from({ length: TOP_LIMIT }, (_, index) => (
        <li key={index} className="flex items-center gap-2 text-[13px]">
          <Skeleton inline={false} className="size-6 shrink-0 rounded-full" />
          <span className="min-w-0 flex-1">
            <Skeleton className="w-28" />
          </span>
          <Skeleton className="w-14" />
        </li>
      ))}
    </ul>
  )
}

function DebtorsList({ debtors }) {
  if (debtors.length === 0) {
    return <p className="m-0 text-[13px] text-ink-muted">Ninguém devendo na cantina.</p>
  }

  return (
    <ul className="m-0 flex list-none flex-col gap-1.5 p-0">
      {debtors.map((debtor) => (
        <li key={debtor.id} className="flex items-center gap-2 text-[13px]">
          <Avatar initials={initials(debtor.name)} size="sm" />
          <span className="min-w-0 flex-1 truncate">{debtor.name}</span>
          <span className="font-semibold tabular-nums">{formatBRL(debtor.openCents)}</span>
        </li>
      ))}
    </ul>
  )
}

export default function FiadosCard({ debtors }) {
  const summary = debtors?.summary

  return (
    <Panel className="flex flex-col gap-2.5 px-5 py-4">
      <div className="flex items-center justify-between gap-2">
        <h2 className="m-0 text-base leading-[22px] font-medium">Fiados da cantina</h2>
        <PanelLink to={FIADOS_TAB_LINK}>Ver todos</PanelLink>
      </div>
      <div className="grid grid-cols-2 gap-2">
        <div className="flex flex-col rounded-field bg-owed-soft px-3 py-2.5 text-owed">
          <span className="text-xs">A receber</span>
          <span className="text-xl leading-[26px] font-semibold whitespace-nowrap tabular-nums">
            {summary ? formatBRL(summary.totalOpenCents) : <Skeleton className="w-20" />}
          </span>
        </div>
        <div className="flex flex-col rounded-field bg-frame px-3 py-2.5">
          <span className="text-xs text-ink-muted">Pessoas devendo</span>
          <span className="text-xl leading-[26px] font-semibold tabular-nums">
            {summary ? summary.debtorsCount : <Skeleton className="w-8" />}
          </span>
        </div>
      </div>
      {debtors ? <DebtorsList debtors={topDebtors(debtors.items, TOP_LIMIT)} /> : <DebtorsPlaceholder />}
    </Panel>
  )
}
