import Skeleton from '../../../components/ui/Skeleton.jsx'
import { formatBRL } from '../../../lib/format.js'

function Indicator({ label, loading, children, valueClassName = '' }) {
  return (
    <div className="flex min-w-0 flex-col gap-0.5 rounded-panel bg-card px-4 py-3.5 print:break-inside-avoid print:rounded-none print:border print:border-line print:px-3 print:py-2">
      <dt className="text-[13px] text-ink-muted">{label}</dt>
      <dd
        className={`m-0 text-[clamp(16px,4.6vw,22px)] leading-7 font-semibold tracking-tight whitespace-nowrap tabular-nums print:text-base ${valueClassName}`}
      >
        {loading ? <Skeleton className="w-24" /> : children}
      </dd>
    </div>
  )
}

export default function ReportIndicators({ totals }) {
  const loading = totals == null

  return (
    <section aria-labelledby="report-indicators">
      <h2 id="report-indicators" className="sr-only">
        Indicadores do período
      </h2>
      <dl className="m-0 grid grid-cols-2 gap-3 desktop:grid-cols-4 print:grid-cols-4 print:gap-2">
        <Indicator label="Saldo inicial" loading={loading}>
          {!loading && formatBRL(totals.openingCents)}
        </Indicator>
        <Indicator label="Entradas" loading={loading} valueClassName="text-success">
          {!loading && `+ ${formatBRL(totals.inCents)}`}
        </Indicator>
        <Indicator label="Saídas" loading={loading} valueClassName="text-danger">
          {!loading && `\u2212 ${formatBRL(totals.outCents)}`}
        </Indicator>
        <Indicator label="Saldo final" loading={loading}>
          {!loading && formatBRL(totals.closingCents)}
        </Indicator>
      </dl>
    </section>
  )
}
