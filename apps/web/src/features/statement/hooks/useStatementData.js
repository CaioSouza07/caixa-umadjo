import { useCallback, useEffect, useRef, useState } from 'react'
import { getSummary, listTransactions } from '../../transactions/api/transactionsApi.js'
import { useTransactions } from '../../transactions/hooks/useTransactions.js'

export const PAGE_SIZE = 50

const IDLE_MORE = { key: null, loading: false, error: false }

function uniqueById(items) {
  const seen = new Set()
  return items.filter((item) => {
    if (seen.has(item.id)) return false
    seen.add(item.id)
    return true
  })
}

export function useStatementData({ from, to, type, q }) {
  const { version } = useTransactions()
  const [attempt, setAttempt] = useState(0)
  const [summary, setSummary] = useState({ key: null, data: null, error: false, attempt: 0 })
  const [list, setList] = useState({
    key: null,
    items: null,
    totalItems: 0,
    pages: 0,
    error: false,
    attempt: 0,
  })
  const [more, setMore] = useState(IDLE_MORE)
  const loaded = useRef({ key: null, pages: 0 })
  const generation = useRef(0)

  const periodKey = `${from}|${to}`
  const listKey = `${periodKey}|${type}|${q}`

  useEffect(() => {
    let active = true

    getSummary(from, to)
      .then((data) => {
        if (active) setSummary({ key: periodKey, data, error: false, attempt })
      })
      .catch(() => {
        if (!active) return
        setSummary((current) =>
          current.key === periodKey
            ? { ...current, error: true, attempt }
            : { key: periodKey, data: null, error: true, attempt },
        )
      })

    return () => {
      active = false
    }
  }, [from, to, periodKey, version, attempt])

  useEffect(() => {
    let active = true
    generation.current += 1
    const pages = loaded.current.key === listKey ? Math.max(loaded.current.pages, 1) : 1
    const params = { from, to, type, q, size: PAGE_SIZE }

    Promise.all(Array.from({ length: pages }, (_, page) => listTransactions({ ...params, page })))
      .then((responses) => {
        if (!active) return
        loaded.current = { key: listKey, pages }
        setList({
          key: listKey,
          items: uniqueById(responses.flatMap((response) => response.items)),
          totalItems: responses[responses.length - 1].totalItems,
          pages,
          error: false,
          attempt,
        })
        setMore(IDLE_MORE)
      })
      .catch(() => {
        if (!active) return
        setList((current) =>
          current.key === listKey
            ? { ...current, error: true, attempt }
            : { key: listKey, items: null, totalItems: 0, pages: 0, error: true, attempt },
        )
      })

    return () => {
      active = false
    }
  }, [from, to, type, q, listKey, version, attempt])

  const summaryData = summary.key === periodKey ? summary.data : null
  const summaryError = summary.key === periodKey && summary.error
  const items = list.key === listKey ? list.items : null
  const listError = list.key === listKey && list.error
  const error = summaryError || listError
  const loadingMore = more.key === listKey && more.loading

  const loadMore = useCallback(() => {
    if (loadingMore || items == null) return
    const started = generation.current
    const page = list.pages
    setMore({ key: listKey, loading: true, error: false })

    listTransactions({ from, to, type, q, size: PAGE_SIZE, page })
      .then((response) => {
        if (generation.current !== started) {
          setMore(IDLE_MORE)
          return
        }
        loaded.current = { key: listKey, pages: page + 1 }
        setList((current) => ({
          ...current,
          items: uniqueById([...current.items, ...response.items]),
          totalItems: response.totalItems,
          pages: page + 1,
        }))
        setMore(IDLE_MORE)
      })
      .catch(() => {
        setMore(
          generation.current === started ? { key: listKey, loading: false, error: true } : IDLE_MORE,
        )
      })
  }, [loadingMore, items, list.pages, listKey, from, to, type, q])

  const retry = useCallback(() => setAttempt((current) => current + 1), [])

  return {
    totals: summaryData?.period ?? null,
    items,
    totalItems: items == null ? 0 : list.totalItems,
    hasMore: items != null && items.length < list.totalItems,
    loading: (summaryData == null && !summaryError) || (items == null && !listError),
    error,
    retrying: error && (summary.attempt < attempt || list.attempt < attempt),
    retry,
    loadMore,
    loadingMore,
    loadMoreError: more.key === listKey && more.error,
  }
}
