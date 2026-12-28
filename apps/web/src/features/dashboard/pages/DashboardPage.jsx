import { useEffect, useMemo, useRef } from 'react'
import Alert from '../../../components/ui/Alert.jsx'
import Button from '../../../components/ui/Button.jsx'
import { currentMonth, monthKey } from '../../../lib/date.js'
import { formatMonthLong, formatMonthShort } from '../../../lib/format.js'
import { useFiados } from '../../cantina/hooks/useFiados.js'
import { summarizeFiados } from '../../cantina/utils/fiadosSummary.js'
import { usePeriod } from '../../period/hooks/usePeriod.js'
import { useTransactionDetails } from '../../transactions/hooks/useTransactionDetails.js'
import { useTransactionFormModal } from '../../transactions/hooks/useTransactionFormModal.js'
import BalanceCard from '../components/BalanceCard.jsx'
import CashFlowChart from '../components/CashFlowChart.jsx'
import ClosingCard from '../components/ClosingCard.jsx'
import FiadosCard from '../components/FiadosCard.jsx'
import RecentTransactions from '../components/RecentTransactions.jsx'
import StatCards from '../components/StatCards.jsx'
import { closingKey, RECENT_LIMIT, useDashboardData } from '../hooks/useDashboardData.js'

export default function DashboardPage() {
  const { openNewTransaction } = useTransactionFormModal()
  const { openTransactionDetails } = useTransactionDetails()
  const { period, setPeriod } = usePeriod()
  const fiados = useFiados()
  const { year, month } = currentMonth()
  const { data, loading, error, retrying, retry } = useDashboardData(monthKey(year, month), period)
  const closing = data?.closingKey === closingKey(period) ? data.closing : null
  const hadError = useRef(error)

  useEffect(() => {
    if (hadError.current && !error) {
      const active = document.activeElement
      if (!active || active === document.body) document.querySelector('main')?.focus()
    }
    hadError.current = error
  }, [error])

  const fiadosSummary = useMemo(() => summarizeFiados(fiados), [fiados])
  const periodLabel = formatMonthShort(year, month)

  return (
    <div className="flex flex-col gap-4 desktop:min-h-full">
      <h1 className="sr-only">Dashboard</h1>
      {error && (
        <Alert
          action={
            <Button variant="secondary" size="sm" loading={retrying} keepFocusWhileLoading onClick={retry}>
              Tentar novamente
            </Button>
          }
        >
          Não foi possível carregar o painel.
        </Alert>
      )}
      <div
        aria-busy={loading || undefined}
        className="grid gap-4 desktop:flex-1 desktop:grid-cols-[minmax(0,1fr)_320px]"
      >
        <div className="flex min-w-0 flex-col gap-3.5">
          <StatCards monthName={formatMonthLong(month)} totals={data?.totals} />
          <CashFlowChart weeks={data?.weeks} periodLabel={periodLabel} />
          <div className="grid grid-cols-[repeat(auto-fit,minmax(280px,1fr))] gap-3.5">
            <FiadosCard summary={fiadosSummary} />
            <ClosingCard period={period} onPeriodChange={setPeriod} closing={closing} />
          </div>
        </div>
        <aside
          aria-labelledby="caixa-departamento"
          className="box-border flex min-w-0 flex-col gap-3.5 rounded-3xl bg-card p-4 max-desktop:order-first"
        >
          <h2 id="caixa-departamento" className="m-0 text-base leading-[22px] font-medium">
            Caixa do departamento
          </h2>
          <BalanceCard balanceCents={data?.balanceCents} onNewTransaction={openNewTransaction} />
          <RecentTransactions
            transactions={data?.recent}
            placeholderCount={RECENT_LIMIT}
            onSelect={openTransactionDetails}
          />
        </aside>
      </div>
    </div>
  )
}
