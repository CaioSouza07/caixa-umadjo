import { Printer } from 'lucide-react'
import { useEffect, useMemo, useRef, useState } from 'react'
import { flushSync } from 'react-dom'
import Alert from '../../../components/ui/Alert.jsx'
import Breadcrumb from '../../../components/ui/Breadcrumb.jsx'
import Button from '../../../components/ui/Button.jsx'
import { todayISO } from '../../../lib/date.js'
import PeriodButton from '../../period/components/PeriodButton.jsx'
import { usePeriodSearchParams } from '../../period/hooks/usePeriodSearchParams.js'
import { formatPeriod, periodMonthKeys } from '../../period/utils/period.js'
import ReportIndicators from '../components/ReportIndicators.jsx'
import ReportMonthly from '../components/ReportMonthly.jsx'
import ReportTransactions from '../components/ReportTransactions.jsx'
import { useReportData } from '../hooks/useReportData.js'
import { generatedOnText, reportTitle } from '../utils/report.js'

const ACTION_CLASS = 'max-desktop:h-11 max-desktop:px-3'

function useGeneratedOn() {
  const [generatedOn, setGeneratedOn] = useState(() => todayISO())

  useEffect(() => {
    const refresh = () => flushSync(() => setGeneratedOn(todayISO()))
    window.addEventListener('beforeprint', refresh)
    return () => window.removeEventListener('beforeprint', refresh)
  }, [])

  return generatedOn
}

export default function ReportPage() {
  const { period, changePeriod } = usePeriodSearchParams()
  const { data, loading, error, retrying, retry } = useReportData(period)
  const generatedOn = useGeneratedOn()
  const monthKeys = useMemo(() => periodMonthKeys(period), [period])
  const hadError = useRef(error)

  useEffect(() => {
    if (hadError.current && !error) {
      const active = document.activeElement
      if (!active || active === document.body) document.querySelector('main')?.focus()
    }
    hadError.current = error
  }, [error])

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-col gap-3 desktop:flex-row desktop:items-center desktop:justify-between print:hidden">
        <Breadcrumb items={[{ label: 'Dashboard', to: '/' }]}>
          <h1 className="m-0 text-2xl leading-[30px] font-bold">
            Relatório{' '}
            <span className="font-medium text-ink-muted">· {formatPeriod(period)}</span>
          </h1>
        </Breadcrumb>
        <div className="grid grid-cols-2 gap-2 desktop:flex desktop:items-center">
          <PeriodButton
            variant="button"
            label="Alterar período"
            value={period}
            onChange={changePeriod}
            className={ACTION_CLASS}
          />
          <Button
            size="sm"
            onClick={() => window.print()}
            disabled={data == null}
            className={ACTION_CLASS}
          >
            <Printer size={16} aria-hidden="true" />
            Imprimir / PDF
          </Button>
        </div>
      </div>
      <header className="hidden print:block">
        <p className="m-0 text-xl leading-7 font-bold">{reportTitle(period)}</p>
        <p className="m-0 text-[13px] text-ink-muted">{generatedOnText(generatedOn)}</p>
      </header>
      {error && (
        <Alert
          className="print:hidden"
          action={
            <Button
              variant="secondary"
              size="sm"
              loading={retrying}
              keepFocusWhileLoading
              onClick={retry}
            >
              Tentar novamente
            </Button>
          }
        >
          Não foi possível carregar o relatório.
        </Alert>
      )}
      <div aria-busy={loading || retrying || undefined} className="flex flex-col gap-4">
        <ReportIndicators totals={data?.totals} />
        <ReportMonthly months={data?.months} monthKeys={monthKeys} />
        <ReportTransactions transactions={data?.transactions} />
      </div>
    </div>
  )
}
