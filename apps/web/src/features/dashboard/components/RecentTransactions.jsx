import Skeleton from '../../../components/ui/Skeleton.jsx'
import { formatDateBR, formatSignedBRL } from '../../../lib/format.js'
import TransactionIcon from '../../transactions/components/TransactionIcon.jsx'
import { signedAmount } from '../../transactions/utils/summary.js'
import PanelLink from './PanelLink.jsx'

const ROW_CLASS = 'flex items-center gap-2.5 rounded-field bg-frame p-2.5'
const LIST_CLASS = 'm-0 flex list-none flex-col gap-2 p-0'

function PlaceholderRows({ count }) {
  return (
    <ul className={LIST_CLASS}>
      {Array.from({ length: count }, (_, index) => (
        <li key={index} className={ROW_CLASS}>
          <Skeleton inline={false} className="size-8.5 shrink-0 rounded-full" />
          <div className="flex min-w-0 flex-1 flex-col">
            <span className="text-[13px] font-medium">
              <Skeleton className="w-36" />
            </span>
            <span className="text-[11px]">
              <Skeleton className="w-16" />
            </span>
          </div>
          <span className="text-[13px] font-semibold">
            <Skeleton className="w-16" />
          </span>
        </li>
      ))}
    </ul>
  )
}

function TransactionRows({ transactions }) {
  return (
    <ul className={LIST_CLASS}>
      {transactions.map((transaction) => {
        const amount = signedAmount(transaction)
        return (
          <li key={transaction.id} className={ROW_CLASS}>
            <TransactionIcon type={transaction.type} />
            <div className="flex min-w-0 flex-1 flex-col">
              <span className="truncate text-[13px] font-medium">{transaction.description}</span>
              <span className="text-[11px] text-ink-muted">{formatDateBR(transaction.date)}</span>
            </div>
            <span
              className={`text-[13px] font-semibold whitespace-nowrap tabular-nums ${
                amount < 0 ? 'text-danger' : 'text-success'
              }`}
            >
              {formatSignedBRL(amount)}
            </span>
          </li>
        )
      })}
    </ul>
  )
}

export default function RecentTransactions({ transactions, placeholderCount = 5 }) {
  let content
  if (transactions == null) content = <PlaceholderRows count={placeholderCount} />
  else if (transactions.length > 0) content = <TransactionRows transactions={transactions} />
  else content = <p className="m-0 text-[13px] text-ink-muted">Nenhum lançamento ainda.</p>

  return (
    <div className="flex flex-col gap-3.5">
      <div className="flex items-center justify-between gap-2">
        <h2 className="m-0 text-base leading-[22px] font-medium">Últimos lançamentos</h2>
        <PanelLink to="/extrato" variant="filled">
          Ver extrato
        </PanelLink>
      </div>
      {content}
    </div>
  )
}
