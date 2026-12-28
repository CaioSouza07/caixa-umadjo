import TransactionList, {
  TransactionListPlaceholder,
} from '../../transactions/components/TransactionList.jsx'
import PanelLink from './PanelLink.jsx'

export default function RecentTransactions({ transactions, placeholderCount = 5, onSelect }) {
  let content
  if (transactions == null) content = <TransactionListPlaceholder count={placeholderCount} />
  else if (transactions.length > 0) {
    content = <TransactionList transactions={transactions} onSelect={onSelect} />
  } else content = <p className="m-0 text-[13px] text-ink-muted">Nenhum lançamento ainda.</p>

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
