import Avatar from '../../../components/ui/Avatar.jsx'
import { formatBRL, initials } from '../../../lib/format.js'
import Panel from './Panel.jsx'
import PanelLink from './PanelLink.jsx'

export default function FiadosCard({ summary }) {
  const { openCents, peopleCount, topDebtors } = summary

  return (
    <Panel className="flex flex-col gap-2.5 px-5 py-4">
      <div className="flex items-center justify-between gap-2">
        <h2 className="m-0 text-base leading-[22px] font-medium">Fiados da cantina</h2>
        <PanelLink to="/cantina">Ver todos</PanelLink>
      </div>
      <div className="grid grid-cols-2 gap-2">
        <div className="flex flex-col rounded-field bg-owed-soft px-3 py-2.5 text-owed">
          <span className="text-xs">A receber</span>
          <span className="text-xl leading-[26px] font-semibold whitespace-nowrap tabular-nums">
            {formatBRL(openCents)}
          </span>
        </div>
        <div className="flex flex-col rounded-field bg-frame px-3 py-2.5">
          <span className="text-xs text-ink-muted">Pessoas devendo</span>
          <span className="text-xl leading-[26px] font-semibold tabular-nums">{peopleCount}</span>
        </div>
      </div>
      {topDebtors.length > 0 ? (
        <ul className="m-0 flex list-none flex-col gap-1.5 p-0">
          {topDebtors.map((debtor) => (
            <li key={debtor.person} className="flex items-center gap-2 text-[13px]">
              <Avatar initials={initials(debtor.person)} size="sm" />
              <span className="min-w-0 flex-1 truncate">{debtor.person}</span>
              <span className="font-semibold tabular-nums">{formatBRL(debtor.amountCents)}</span>
            </li>
          ))}
        </ul>
      ) : (
        <p className="m-0 text-[13px] text-ink-muted">Ninguém devendo na cantina.</p>
      )}
    </Panel>
  )
}
