import Skeleton from '../../../components/ui/Skeleton.jsx'
import { formatBRL, formatSignedBRL } from '../../../lib/format.js'
import { formatMonthRowLabel } from '../utils/report.js'

const TH_CLASS = 'px-3 py-2 text-[12px] font-medium text-ink-muted'
const TD_CLASS = 'px-3 py-2.5'
const NUMBER_CLASS = 'text-right whitespace-nowrap tabular-nums'

function resultClass(cents) {
  if (cents > 0) return 'text-success'
  if (cents < 0) return 'text-danger'
  return ''
}

function formatResult(cents) {
  return cents === 0 ? formatBRL(0) : formatSignedBRL(cents)
}

function placeholderRows(monthKeys) {
  return monthKeys.map((key) => ({ month: key, label: formatMonthRowLabel(key), placeholder: true }))
}

function Value({ row, children }) {
  return row.placeholder ? <Skeleton className="w-20" /> : children
}

function MonthTable({ rows }) {
  return (
    <table className="w-full border-collapse text-[13px] max-desktop:hidden print:table">
      <thead>
        <tr className="border-b border-line">
          <th scope="col" className={`${TH_CLASS} text-left`}>
            Mês
          </th>
          <th scope="col" className={`${TH_CLASS} text-right`}>
            Entradas
          </th>
          <th scope="col" className={`${TH_CLASS} text-right`}>
            Saídas
          </th>
          <th scope="col" className={`${TH_CLASS} text-right`}>
            Resultado
          </th>
          <th scope="col" className={`${TH_CLASS} text-right`}>
            Saldo no fim
          </th>
        </tr>
      </thead>
      <tbody>
        {rows.map((row) => (
          <tr key={row.month} className="border-b border-line last:border-b-0">
            <th scope="row" className={`${TD_CLASS} text-left font-medium`}>
              {row.label}
            </th>
            <td className={`${TD_CLASS} ${NUMBER_CLASS}`}>
              <Value row={row}>{formatBRL(row.inCents)}</Value>
            </td>
            <td className={`${TD_CLASS} ${NUMBER_CLASS}`}>
              <Value row={row}>{formatBRL(row.outCents)}</Value>
            </td>
            <td className={`${TD_CLASS} ${NUMBER_CLASS} font-semibold ${resultClass(row.resultCents)}`}>
              <Value row={row}>{formatResult(row.resultCents)}</Value>
            </td>
            <td className={`${TD_CLASS} ${NUMBER_CLASS} font-semibold`}>
              <Value row={row}>{formatBRL(row.closingCents)}</Value>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}

function CardValue({ label, row, className = '', children }) {
  return (
    <div className="flex min-w-0 flex-col">
      <dt className="text-[12px] text-ink-muted">{label}</dt>
      <dd className={`m-0 text-sm font-semibold whitespace-nowrap tabular-nums ${className}`}>
        <Value row={row}>{children}</Value>
      </dd>
    </div>
  )
}

function MonthCards({ rows }) {
  return (
    <ul className="m-0 flex list-none flex-col gap-2 p-0 desktop:hidden print:hidden">
      {rows.map((row) => (
        <li key={row.month} className="flex flex-col gap-2 rounded-field bg-frame p-3">
          <h3 className="m-0 text-sm font-semibold">{row.label}</h3>
          <dl className="m-0 grid grid-cols-2 gap-x-3 gap-y-2">
            <CardValue label="Entradas" row={row}>
              {formatBRL(row.inCents)}
            </CardValue>
            <CardValue label="Saídas" row={row}>
              {formatBRL(row.outCents)}
            </CardValue>
            <CardValue label="Resultado" row={row} className={resultClass(row.resultCents)}>
              {formatResult(row.resultCents)}
            </CardValue>
            <CardValue label="Saldo no fim" row={row}>
              {formatBRL(row.closingCents)}
            </CardValue>
          </dl>
        </li>
      ))}
    </ul>
  )
}

export default function ReportMonthly({ months, monthKeys }) {
  const rows = months ?? placeholderRows(monthKeys)

  return (
    <section
      aria-labelledby="report-monthly"
      className="flex flex-col gap-3 rounded-panel bg-card p-4 print:rounded-none print:p-0"
    >
      <h2 id="report-monthly" className="m-0 text-base leading-[22px] font-semibold">
        Mês a mês
      </h2>
      <MonthTable rows={rows} />
      <MonthCards rows={rows} />
    </section>
  )
}
