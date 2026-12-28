import { useCallback, useMemo, useState } from 'react'
import { defaultPeriod, samePeriod } from '../utils/period.js'
import { PeriodContext } from './PeriodContext.js'

export default function PeriodProvider({ children }) {
  const [period, setPeriodState] = useState(() => defaultPeriod())

  const setPeriod = useCallback(
    ({ from, to }) =>
      setPeriodState((current) => (samePeriod(current, { from, to }) ? current : { from, to })),
    [],
  )

  const value = useMemo(() => ({ period, setPeriod }), [period, setPeriod])

  return <PeriodContext value={value}>{children}</PeriodContext>
}
