import { useCallback, useEffect, useState } from 'react'
import { getSummary, listTransactions } from '../../transactions/api/transactionsApi.js'
import { useTransactions } from '../../transactions/hooks/useTransactions.js'
import { toDashboardSummary } from '../../transactions/utils/summary.js'

export const RECENT_LIMIT = 5

export function useDashboardData(period) {
  const { version } = useTransactions()
  const [state, setState] = useState({ data: null, loading: true, error: false, retrying: false })
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    let active = true

    Promise.all([getSummary(period, period), listTransactions({ size: RECENT_LIMIT })])
      .then(([summary, recent]) => {
        if (!active) return
        setState({
          data: { ...toDashboardSummary(summary), recent: recent.items },
          loading: false,
          error: false,
          retrying: false,
        })
      })
      .catch(() => {
        if (!active) return
        setState((current) => ({ ...current, loading: false, error: true, retrying: false }))
      })

    return () => {
      active = false
    }
  }, [period, version, attempt])

  const retry = useCallback(() => {
    setState((current) => ({ ...current, loading: current.data == null, retrying: true }))
    setAttempt((current) => current + 1)
  }, [])

  return { ...state, retry }
}
