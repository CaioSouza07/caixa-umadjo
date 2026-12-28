import { FileText, Plus } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router'
import Alert from '../../../components/ui/Alert.jsx'
import Breadcrumb from '../../../components/ui/Breadcrumb.jsx'
import Button from '../../../components/ui/Button.jsx'
import PeriodButton from '../../period/components/PeriodButton.jsx'
import { formatPeriod } from '../../period/utils/period.js'
import { reportLink } from '../../report/utils/report.js'
import { useTransactionDetails } from '../../transactions/hooks/useTransactionDetails.js'
import { useTransactionFormModal } from '../../transactions/hooks/useTransactionFormModal.js'
import StatementFilters from '../components/StatementFilters.jsx'
import StatementResults from '../components/StatementResults.jsx'
import StatementTotals from '../components/StatementTotals.jsx'
import { useDebouncedValue } from '../hooks/useDebouncedValue.js'
import { useStatementData } from '../hooks/useStatementData.js'
import { useStatementParams } from '../hooks/useStatementParams.js'

const SEARCH_DEBOUNCE_MS = 300
const ACTION_CLASS = 'max-desktop:h-11 max-desktop:px-3'

export default function StatementPage() {
  const { openNewTransaction } = useTransactionFormModal()
  const { openTransactionDetails } = useTransactionDetails()
  const { period, type, search, changePeriod, changeType, changeSearch } = useStatementParams()
  const [searchInput, setSearchInput] = useState(search)
  const debouncedSearch = useDebouncedValue(searchInput, SEARCH_DEBOUNCE_MS)
  const data = useStatementData({ from: period.from, to: period.to, type, q: search })
  const hadError = useRef(data.error)

  useEffect(() => {
    changeSearch(debouncedSearch)
  }, [debouncedSearch, changeSearch])

  useEffect(() => {
    if (hadError.current && !data.error) {
      const active = document.activeElement
      if (!active || active === document.body) document.querySelector('main')?.focus()
    }
    hadError.current = data.error
  }, [data.error])

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-col gap-3 desktop:flex-row desktop:items-center desktop:justify-between">
        <Breadcrumb items={[{ label: 'Dashboard', to: '/' }]}>
          <h1 className="m-0 text-2xl leading-[30px] font-bold">Extrato</h1>
        </Breadcrumb>
        <div className="grid grid-cols-2 gap-2 desktop:flex desktop:items-center">
          <PeriodButton
            variant="button"
            value={period}
            onChange={changePeriod}
            className={`col-span-2 ${ACTION_CLASS}`}
          />
          <Button
            as={Link}
            to={reportLink(period)}
            variant="secondary"
            size="sm"
            className={`no-underline ${ACTION_CLASS}`}
          >
            <FileText size={16} aria-hidden="true" />
            Gerar relatório
          </Button>
          <Button size="sm" onClick={openNewTransaction} className={ACTION_CLASS}>
            <Plus size={16} aria-hidden="true" />
            Novo lançamento
          </Button>
        </div>
      </div>
      {data.error && (
        <Alert
          action={
            <Button
              variant="secondary"
              size="sm"
              loading={data.retrying}
              keepFocusWhileLoading
              onClick={data.retry}
            >
              Tentar novamente
            </Button>
          }
        >
          Não foi possível carregar o extrato.
        </Alert>
      )}
      <div aria-busy={data.loading || data.retrying || undefined} className="flex flex-col gap-4">
        <StatementTotals periodLabel={formatPeriod(period)} totals={data.totals} />
        <div className="flex flex-col gap-4 rounded-panel bg-card p-4">
          <StatementFilters
            search={searchInput}
            onSearchChange={setSearchInput}
            type={type}
            onTypeChange={changeType}
          />
          <StatementResults
            items={data.items}
            totalItems={data.totalItems}
            hasMore={data.hasMore}
            search={search}
            loadingMore={data.loadingMore}
            loadMoreError={data.loadMoreError}
            onLoadMore={data.loadMore}
            onSelect={openTransactionDetails}
          />
        </div>
      </div>
    </div>
  )
}
