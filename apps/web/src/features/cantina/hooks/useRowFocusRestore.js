import { useEffect, useRef } from 'react'

const ROW_SELECTOR = '[data-row]'
const FOCUSABLE = 'button:not([disabled]), a[href]'

function rows(container) {
  return container ? [...container.querySelectorAll(ROW_SELECTOR)] : []
}

function focusTarget(row) {
  return row.matches(FOCUSABLE) ? row : row.querySelector(FOCUSABLE)
}

function focusLost() {
  const active = document.activeElement
  return !active || active === document.body
}

const mainElement = () => document.querySelector('main')

export function useRowFocusRestore(items, fallback = mainElement) {
  const listRef = useRef(null)
  const lastFocus = useRef(null)
  const fallbackRef = useRef(fallback)

  useEffect(() => {
    fallbackRef.current = fallback
  }, [fallback])

  useEffect(() => {
    const last = lastFocus.current
    if (!last || last.element.isConnected || !focusLost()) return
    lastFocus.current = null
    const candidates = rows(listRef.current)
    const row = candidates[Math.min(last.index, candidates.length - 1)]
    const target = (row && focusTarget(row)) ?? fallbackRef.current(listRef.current)
    target?.focus()
  }, [items])

  useEffect(
    () => () => {
      const last = lastFocus.current
      if (last && !last.element.isConnected && focusLost()) mainElement()?.focus()
    },
    [],
  )

  const onFocus = (event) => {
    const index = rows(listRef.current).findIndex((row) => row.contains(event.target))
    if (index >= 0) lastFocus.current = { element: event.target, index }
  }

  const onBlur = (event) => {
    const next = event.relatedTarget
    if (next && !listRef.current?.contains(next) && !next.closest('[role="dialog"]')) {
      lastFocus.current = null
    }
  }

  return { listRef, onFocus, onBlur }
}
