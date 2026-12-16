import Skeleton from '../../../components/ui/Skeleton.jsx'
import { formatBRL } from '../../../lib/format.js'
import TransactionIcon from '../../transactions/components/TransactionIcon.jsx'

function StatCard({ type, label, valueCents, note, className = '' }) {
  return (
    <div className={`flex min-w-0 flex-col gap-2 rounded-panel bg-card p-3.5 ${className}`}>
      <div className="flex items-center gap-2">
        <TransactionIcon type={type} size="sm" />
        <span className="text-[13px] font-medium">{label}</span>
      </div>
      <span className="text-[clamp(18px,5.2vw,24px)] leading-[1.25] font-medium tracking-tight whitespace-nowrap tabular-nums desktop:text-2xl desktop:leading-[30px]">
        {valueCents == null ? <Skeleton className="w-28" /> : formatBRL(valueCents)}
      </span>
      <span className="text-xs text-ink-muted">{note}</span>
    </div>
  )
}

export default function StatCards({ monthName, totals }) {
  return (
    <div className="@container">
      <div className="grid grid-cols-2 gap-3 desktop:@min-[600px]:grid-cols-3">
        <StatCard
          type="IN"
          label="Entradas"
          valueCents={totals?.inCents}
          note={`${monthName}, inclui cantina`}
        />
        <StatCard type="OUT" label="Saídas" valueCents={totals?.outCents} note={monthName} />
        <StatCard
          type="CANTINA"
          label="Cantina"
          valueCents={totals?.cantinaCents}
          note="Vendas lançadas no mês"
          className="col-span-2 desktop:@min-[600px]:col-span-1"
        />
      </div>
    </div>
  )
}
