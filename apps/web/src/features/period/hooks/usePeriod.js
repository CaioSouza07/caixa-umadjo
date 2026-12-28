import { useContext } from 'react'
import { PeriodContext } from '../context/PeriodContext.js'

export function usePeriod() {
  const context = useContext(PeriodContext)
  if (!context) throw new Error('usePeriod deve ser usado dentro de PeriodProvider')
  return context
}
