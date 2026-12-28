import { useCallback, useEffect, useMemo } from 'react'
import { useSearchParams } from 'react-router'
import { readPeriod } from '../utils/period.js'
import { usePeriod } from './usePeriod.js'

export function usePeriodSearchParams() {
  const [searchParams, setSearchParams] = useSearchParams()
  const { period: sharedPeriod, setPeriod } = usePeriod()

  const rawFrom = searchParams.get('de')
  const rawTo = searchParams.get('ate')
  const urlPeriod = useMemo(() => readPeriod(rawFrom, rawTo), [rawFrom, rawTo])
  const period = urlPeriod ?? sharedPeriod

  const updateParams = useCallback(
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
    else updateParams({ de: sharedPeriod.from, ate: sharedPeriod.to })
  }, [urlPeriod, sharedPeriod.from, sharedPeriod.to, setPeriod, updateParams])

  const changePeriod = useCallback(
    (next) => {
      setPeriod(next)
      updateParams({ de: next.from, ate: next.to })
    },
    [setPeriod, updateParams],
  )

  return { period, changePeriod, searchParams, updateParams }
}
