import { useCallback, useEffect, useState } from 'react'
import { listOpenDebtors } from '../../cantina/api/canteensApi.js'
import { getSummary, listTransactions } from '../../transactions/api/transactionsApi.js'
import { useTransactions } from '../../transactions/hooks/useTransactions.js'
import { toClosing, toDashboardSummary } from '../../transactions/utils/summary.js'

export const RECENT_LIMIT = 5

export function closingKey({ from, to }) {
  return `${from}|${to}`
}

export function useDashboardData(month, closingPeriod) {
  const { version } = useTransactions()
  const [state, setState] = useState({ data: null, loading: true, error: false, retrying: false })
  const [attempt, setAttempt] = useState(0)
  const { from, to } = closingPeriod

  useEffect(() => {
    let active = true
    const sameAsMonth = from === month && to === month

    Promise.all([
      getSummary(month, month),
      listTransactions({ size: RECENT_LIMIT }),
      sameAsMonth ? null : getSummary(from, to),
      listOpenDebtors(),
    ])
      .then(([summary, recent, periodSummary, debtors]) => {
        if (!active) return
        const dashboard = toDashboardSummary(summary)
        setState({
          data: {
            ...dashboard,
            closing: periodSummary ? toClosing(periodSummary) : dashboard.closing,
            closingKey: closingKey({ from, to }),
            recent: recent.items,
            debtors,
          },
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
  }, [month, from, to, version, attempt])

  const retry = useCallback(() => {
    setState((current) => ({ ...current, loading: current.data == null, retrying: true }))
    setAttempt((current) => current + 1)
  }, [])

  return { ...state, retry }
}
