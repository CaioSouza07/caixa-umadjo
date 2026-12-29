import { useCallback, useEffect, useState } from 'react'
import { getSummary, listAllTransactions } from '../../transactions/api/transactionsApi.js'
import { useTransactions } from '../../transactions/hooks/useTransactions.js'
import { uniqueById } from '../../transactions/utils/transaction.js'
import { buildReport } from '../utils/report.js'

export function useReportData({ from, to }) {
  const { version } = useTransactions()
  const [attempt, setAttempt] = useState(0)
  const [state, setState] = useState({ key: null, data: null, error: false, attempt: 0 })
  const key = `${from}|${to}`

  useEffect(() => {
    let active = true

    Promise.all([getSummary(from, to), listAllTransactions({ from, to })])
      .then(([summary, items]) => {
        if (!active) return
        const data = buildReport({ from, to }, summary, uniqueById(items))
        setState({ key, data, error: false, attempt })
      })
      .catch(() => {
        if (!active) return
        setState((current) =>
          current.key === key
            ? { ...current, error: true, attempt }
            : { key, data: null, error: true, attempt },
        )
      })

    return () => {
      active = false
    }
  }, [from, to, key, version, attempt])

  const retry = useCallback(() => setAttempt((current) => current + 1), [])

  const data = state.key === key ? state.data : null
  const error = state.key === key && state.error

  return {
    data,
    loading: data == null && !error,
    error,
    retrying: error && state.attempt < attempt,
    retry,
  }
}
