import { useCallback, useRef, useState } from 'react'

export const DOUBLE_CLICK_GUARD_MS = 500

export function useConfirmAction() {
  const [state, setState] = useState({ confirming: null, busy: null })
  const confirmingRef = useRef(null)
  const armedAt = useRef(0)
  const busyRef = useRef(false)

  const cancel = useCallback(() => {
    confirmingRef.current = null
    setState((current) => ({ ...current, confirming: null }))
  }, [])

  const request = useCallback(async (key, run) => {
    if (busyRef.current) return
    if (confirmingRef.current !== key) {
      confirmingRef.current = key
      armedAt.current = performance.now()
      setState({ confirming: key, busy: null })
      return
    }
    if (performance.now() - armedAt.current < DOUBLE_CLICK_GUARD_MS) return

    busyRef.current = true
    confirmingRef.current = null
    setState({ confirming: null, busy: key })
    try {
      await run()
    } finally {
      busyRef.current = false
      setState((current) => ({ ...current, busy: null }))
    }
  }, [])

  return { confirming: state.confirming, busy: state.busy, request, cancel }
}
