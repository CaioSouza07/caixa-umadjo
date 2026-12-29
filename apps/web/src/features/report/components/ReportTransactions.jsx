import Skeleton from '../../../components/ui/Skeleton.jsx'
import { formatBRL, formatDateBR, formatSignedBRL } from '../../../lib/format.js'
import { signedAmount } from '../../transactions/utils/summary.js'
import { sumTransactions } from '../utils/report.js'

const PLACEHOLDER_ROWS = 6
const TH_CLASS = 'px-3 py-2 text-[12px] font-medium text-ink-muted'
const TD_CLASS = 'px-3 py-2.5 align-top'
const DATE_COLUMN = 'w-28 whitespace-nowrap tabular-nums max-desktop:hidden print:table-cell'
const VALUE_COLUMN = 'text-right whitespace-nowrap tabular-nums'

function Head() {
  return (
    <thead>
      <tr className="border-b border-line">
        <th scope="col" className={`${TH_CLASS} ${DATE_COLUMN} text-left`}>
          Data
        </th>
        <th scope="col" className={`${TH_CLASS} text-left`}>
          Descrição
        </th>
        <th scope="col" className={`${TH_CLASS} text-right`}>
          Valor
        </th>
      </tr>
    </thead>
  )
}

function PlaceholderRows() {
  return Array.from({ length: PLACEHOLDER_ROWS }, (_, index) => (
    <tr key={index} className="border-b border-line last:border-b-0">
      <td className={`${TD_CLASS} ${DATE_COLUMN}`}>
        <Skeleton className="w-18" />
      </td>
      <td className={TD_CLASS}>
        <Skeleton className="w-40" />
      </td>
      <td className={`${TD_CLASS} ${VALUE_COLUMN}`}>
        <Skeleton className="w-20" />
      </td>
    </tr>
  ))
}

function TransactionRows({ transactions }) {
  return transactions.map((transaction) => {
    const amount = signedAmount(transaction)
    const date = formatDateBR(transaction.date)
    return (
      <tr key={transaction.id} className="border-b border-line last:border-b-0">
        <td className={`${TD_CLASS} ${DATE_COLUMN}`}>{date}</td>
        <td className={`${TD_CLASS} wrap-anywhere`}>
          <span className="block">{transaction.description}</span>
          <span className="block text-[12px] text-ink-muted tabular-nums desktop:hidden print:hidden">
            {date}
          </span>
        </td>
        <td
          className={`${TD_CLASS} ${VALUE_COLUMN} font-semibold ${
            amount < 0 ? 'text-danger' : 'text-success'
          }`}
        >
          {formatSignedBRL(amount)}
        </td>
      </tr>
    )
  })
}

function Totals({ transactions }) {
  const { inCents, outCents } = sumTransactions(transactions)
  return (
    <tfoot className="border-t-2 border-line print:[display:table-row-group]">
      <tr>
        <td aria-hidden="true" className={DATE_COLUMN} />
        <th scope="row" className={`${TD_CLASS} text-right font-medium text-ink-muted`}>
          Total de entradas
        </th>
        <td className={`${TD_CLASS} ${VALUE_COLUMN} font-semibold text-success`}>
          {`+ ${formatBRL(inCents)}`}
        </td>
      </tr>
      <tr>
        <td aria-hidden="true" className={DATE_COLUMN} />
        <th scope="row" className={`${TD_CLASS} text-right font-medium text-ink-muted`}>
          Total de saídas
        </th>
        <td className={`${TD_CLASS} ${VALUE_COLUMN} font-semibold text-danger`}>
          {`\u2212 ${formatBRL(outCents)}`}
        </td>
      </tr>
    </tfoot>
  )
}

export default function ReportTransactions({ transactions }) {
  const loading = transactions == null
  const empty = !loading && transactions.length === 0

  return (
    <section
      aria-labelledby="report-transactions"
      className="flex flex-col gap-3 rounded-panel bg-card p-4 print:rounded-none print:p-0"
    >
      <h2 id="report-transactions" className="m-0 text-base leading-[22px] font-semibold">
        Lançamentos do período{loading ? '' : ` (${transactions.length})`}
      </h2>
      {empty ? (
        <p className="m-0 py-6 text-center text-[13px] text-ink-muted">
          Nenhum lançamento nesse período.
        </p>
      ) : (
        <table className="w-full border-collapse text-[13px]">
          <Head />
          <tbody>
            {loading ? <PlaceholderRows /> : <TransactionRows transactions={transactions} />}
          </tbody>
          {!loading && <Totals transactions={transactions} />}
        </table>
      )}
    </section>
  )
}
