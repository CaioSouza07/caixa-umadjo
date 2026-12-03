import { useMemo } from 'react'
import { currentMonth } from '../../../lib/date.js'
import { formatMonthLong, formatMonthShort } from '../../../lib/format.js'
import { useFiados } from '../../cantina/hooks/useFiados.js'
import { summarizeFiados } from '../../cantina/utils/fiadosSummary.js'
import { useNewTransaction } from '../../transactions/hooks/useNewTransaction.js'
import { useTransactions } from '../../transactions/hooks/useTransactions.js'
import {
  computeBalance,
  monthClosing,
  monthTotals,
  recentTransactions,
  weeklyFlow,
} from '../../transactions/utils/summary.js'
import BalanceCard from '../components/BalanceCard.jsx'
import CashFlowChart from '../components/CashFlowChart.jsx'
import ClosingCard from '../components/ClosingCard.jsx'
import FiadosCard from '../components/FiadosCard.jsx'
import RecentTransactions from '../components/RecentTransactions.jsx'
import StatCards from '../components/StatCards.jsx'

export default function DashboardPage() {
  const { transactions, initialBalanceCents } = useTransactions()
  const { openNewTransaction } = useNewTransaction()
  const fiados = useFiados()
  const { year, month } = currentMonth()

  const data = useMemo(
    () => ({
      balanceCents: computeBalance(transactions, initialBalanceCents),
      totals: monthTotals(transactions, year, month),
      weeks: weeklyFlow(transactions, year, month),
      closing: monthClosing(transactions, initialBalanceCents, year, month),
      recent: recentTransactions(transactions, 5),
    }),
    [transactions, initialBalanceCents, year, month],
  )
  const fiadosSummary = useMemo(() => summarizeFiados(fiados), [fiados])
  const periodLabel = formatMonthShort(year, month)

  return (
    <div className="flex flex-col gap-4 desktop:min-h-full">
      <h1 className="sr-only">Dashboard</h1>
      <div className="grid gap-4 desktop:flex-1 desktop:grid-cols-[minmax(0,1fr)_320px]">
        <div className="flex min-w-0 flex-col gap-3.5">
          <StatCards monthName={formatMonthLong(month)} totals={data.totals} />
          <CashFlowChart weeks={data.weeks} periodLabel={periodLabel} />
          <div className="grid grid-cols-[repeat(auto-fit,minmax(280px,1fr))] gap-3.5">
            <FiadosCard summary={fiadosSummary} />
            <ClosingCard periodLabel={periodLabel} closing={data.closing} />
          </div>
        </div>
        <aside
          aria-labelledby="caixa-departamento"
          className="box-border flex min-w-0 flex-col gap-3.5 rounded-3xl bg-card p-4 max-desktop:order-first"
        >
          <h2 id="caixa-departamento" className="m-0 text-base leading-[22px] font-medium">
            Caixa do departamento
          </h2>
          <BalanceCard balanceCents={data.balanceCents} onNewTransaction={openNewTransaction} />
          <RecentTransactions transactions={data.recent} />
        </aside>
      </div>
    </div>
  )
}
