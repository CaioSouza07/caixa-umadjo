import { useCallback } from 'react'
import { usePeriodSearchParams } from '../../period/hooks/usePeriodSearchParams.js'

export const STATEMENT_TYPES = ['IN', 'OUT', 'CANTINA']

export function useStatementParams() {
  const { period, changePeriod, searchParams, updateParams } = usePeriodSearchParams()

  const rawType = searchParams.get('tipo')
  const type = STATEMENT_TYPES.includes(rawType) ? rawType : ''
  const search = (searchParams.get('busca') ?? '').trim()

  const changeType = useCallback((next) => updateParams({ tipo: next }), [updateParams])

  const changeSearch = useCallback(
    (value) => {
      const next = value.trim()
      if (next !== search) updateParams({ busca: next })
    },
    [search, updateParams],
  )

  return { period, type, search, changePeriod, changeType, changeSearch }
}
