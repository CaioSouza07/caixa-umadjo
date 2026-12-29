import SegmentedControl from '../../../components/ui/SegmentedControl.jsx'
import { CANTEENS_TAB, FIADOS_TAB } from '../utils/canteenRoutes.js'

export default function CanteenTabs({ tab, debtorsCount, onChange }) {
  const options = [
    { value: CANTEENS_TAB, label: 'Cantinas' },
    { value: FIADOS_TAB, label: debtorsCount == null ? 'Fiados' : `Fiados (${debtorsCount})` },
  ]

  return (
    <SegmentedControl
      label="Visão da Cantina"
      options={options}
      value={tab}
      onChange={onChange}
      className="w-full desktop:max-w-90"
    />
  )
}
