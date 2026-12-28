import Skeleton from '../../../components/ui/Skeleton.jsx'
import { formatBRL } from '../../../lib/format.js'

function Total({ label, loading, children, className = '', valueClassName = '' }) {
  return (
    <div className={`flex min-w-0 flex-col gap-0.5 ${className}`}>
      <dt className="text-[13px] text-ink-muted">{label}</dt>
      <dd
        className={`m-0 text-[clamp(17px,4.8vw,22px)] leading-7 font-semibold tracking-tight whitespace-nowrap tabular-nums ${valueClassName}`}
      >
        {loading ? <Skeleton className="w-28" /> : children}
      </dd>
    </div>
  )
}

export default function StatementTotals({ periodLabel, totals }) {
  const loading = totals == null

  return (
    <section aria-labelledby="statement-totals" className="rounded-panel bg-card px-5 py-4">
      <h2 id="statement-totals" className="sr-only">
        Totais de {periodLabel}
      </h2>
      <dl className="m-0 grid grid-cols-2 gap-x-4 gap-y-3 desktop:grid-cols-3">
        <Total label="Entradas" loading={loading} valueClassName="text-success">
          {!loading && `+ ${formatBRL(totals.inCents)}`}
        </Total>
        <Total label="Saídas" loading={loading} valueClassName="text-danger">
          {!loading && `\u2212 ${formatBRL(totals.outCents)}`}
        </Total>
        <Total
          label="Saldo final"
          loading={loading}
          className="col-span-2 border-t border-line pt-3 desktop:col-span-1 desktop:border-t-0 desktop:border-l desktop:pt-0 desktop:pl-4"
        >
          {!loading && formatBRL(totals.closingBalanceCents)}
        </Total>
      </dl>
    </section>
  )
}
