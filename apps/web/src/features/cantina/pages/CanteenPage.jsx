import { Plus } from 'lucide-react'
import { useState } from 'react'
import { useSearchParams } from 'react-router'
import Breadcrumb from '../../../components/ui/Breadcrumb.jsx'
import Button from '../../../components/ui/Button.jsx'
import { currentMonth } from '../../../lib/date.js'
import CanteensTab from '../components/CanteensTab.jsx'
import CanteenTabs from '../components/CanteenTabs.jsx'
import DebtorModal from '../components/DebtorModal.jsx'
import FiadosTab from '../components/FiadosTab.jsx'
import { useCanteenDialogs, useShownCanteenYear } from '../hooks/useCanteenDialogs.js'
import { useCanteens, useOpenDebtors } from '../hooks/useCanteenData.js'
import { useFocusAfterRecovery } from '../hooks/useFocusAfterRecovery.js'
import { canteenYears } from '../utils/canteen.js'
import { FIADOS_TAB, readTab, TAB_PARAM } from '../utils/canteenRoutes.js'

export default function CanteenPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const tab = readTab(searchParams)
  const { openNewCanteen } = useCanteenDialogs()
  const thisYear = currentMonth().year
  const [year, setYear] = useState(thisYear)
  const [debtor, setDebtor] = useState(null)
  const canteens = useCanteens(year)
  const debtors = useOpenDebtors()

  useShownCanteenYear(year)
  useFocusAfterRecovery(tab === FIADOS_TAB ? debtors.error : canteens.error)

  const changeTab = (next) => {
    setSearchParams(next === FIADOS_TAB ? { [TAB_PARAM]: FIADOS_TAB } : {})
  }

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-col gap-3 desktop:flex-row desktop:items-center desktop:justify-between">
        <Breadcrumb items={[{ label: 'Dashboard', to: '/' }]}>
          <h1 className="m-0 text-2xl leading-[30px] font-bold">Cantina</h1>
        </Breadcrumb>
        {tab !== FIADOS_TAB && (
          <Button size="sm" onClick={openNewCanteen} className="max-desktop:h-11">
            <Plus size={16} aria-hidden="true" />
            Nova cantina
          </Button>
        )}
      </div>
      <CanteenTabs
        tab={tab}
        debtorsCount={debtors.data?.summary.debtorsCount}
        onChange={changeTab}
      />
      {tab === FIADOS_TAB ? (
        <FiadosTab debtors={debtors} onSelect={setDebtor} />
      ) : (
        <CanteensTab
          year={year}
          years={canteenYears(thisYear)}
          onYearChange={setYear}
          canteens={canteens}
        />
      )}
      {debtor && (
        <DebtorModal
          key={debtor.id}
          debtor={{ id: debtor.id, name: debtor.name }}
          onClose={() => setDebtor(null)}
        />
      )}
    </div>
  )
}
