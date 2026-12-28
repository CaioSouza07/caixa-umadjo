import { useCallback, useEffect, useMemo } from 'react'
import { useSearchParams } from 'react-router'
import { usePeriod } from '../../period/hooks/usePeriod.js'
import { readPeriod } from '../../period/utils/period.js'

export const STATEMENT_TYPES = ['IN', 'OUT', 'CANTINA']

export function useStatementParams() {
  const [searchParams, setSearchParams] = useSearchParams()
  const { period: sharedPeriod, setPeriod } = usePeriod()

  const rawFrom = searchParams.get('de')
  const rawTo = searchParams.get('ate')
  const rawType = searchParams.get('tipo')
  const urlPeriod = useMemo(() => readPeriod(rawFrom, rawTo), [rawFrom, rawTo])
  const period = urlPeriod ?? sharedPeriod
  const type = STATEMENT_TYPES.includes(rawType) ? rawType : ''
  const search = (searchParams.get('busca') ?? '').trim()

  const update = useCallback(
    (changes) =>
      setSearchParams(
        (current) => {
          const next = new URLSearchParams(current)
          Object.entries(changes).forEach(([key, value]) => {
            if (value) next.set(key, value)
            else next.delete(key)
          })
          return next
        },
        { replace: true },
      ),
    [setSearchParams],
  )

  useEffect(() => {
    if (urlPeriod) setPeriod(urlPeriod)
    else update({ de: sharedPeriod.from, ate: sharedPeriod.to })
  }, [urlPeriod, sharedPeriod.from, sharedPeriod.to, setPeriod, update])

  const changePeriod = useCallback(
    (next) => {
      setPeriod(next)
      update({ de: next.from, ate: next.to })
    },
    [setPeriod, update],
  )

  const changeType = useCallback((next) => update({ tipo: next }), [update])

  const changeSearch = useCallback(
    (value) => {
      const next = value.trim()
      if (next !== search) update({ busca: next })
    },
    [search, update],
  )

  return { period, type, search, changePeriod, changeType, changeSearch }
}
