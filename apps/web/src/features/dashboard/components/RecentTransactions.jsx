import { formatDateBR, formatSignedBRL } from '../../../lib/format.js'
import TransactionIcon from '../../transactions/components/TransactionIcon.jsx'
import { signedAmount } from '../../transactions/utils/summary.js'
import PanelLink from './PanelLink.jsx'

export default function RecentTransactions({ transactions }) {
  return (
    <div className="flex flex-col gap-3.5">
      <div className="flex items-center justify-between gap-2">
        <h2 className="m-0 text-base leading-[22px] font-medium">Últimos lançamentos</h2>
        <PanelLink to="/extrato" variant="filled">
          Ver extrato
        </PanelLink>
      </div>
      {transactions.length > 0 ? (
        <ul className="m-0 flex list-none flex-col gap-2 p-0">
          {transactions.map((transaction) => {
            const amount = signedAmount(transaction)
            return (
              <li
                key={transaction.id}
                className="flex items-center gap-2.5 rounded-field bg-frame p-2.5"
              >
                <TransactionIcon type={transaction.type} />
                <div className="flex min-w-0 flex-1 flex-col">
                  <span className="truncate text-[13px] font-medium">
                    {transaction.description}
                  </span>
                  <span className="text-[11px] text-ink-muted">
                    {formatDateBR(transaction.date)}
                  </span>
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
      ) : (
        <p className="m-0 text-[13px] text-ink-muted">Nenhum lançamento ainda.</p>
      )}
    </div>
  )
}
