import { useCallback, useEffect, useRef, useState } from 'react'
import { useTransactions } from '../../transactions/hooks/useTransactions.js'

const IDLE = { key: null, data: null, error: null, attempt: 0 }

export function useVersionedFetch(key, load) {
  const { version } = useTransactions()
  const [attempt, setAttempt] = useState(0)
  const [state, setState] = useState(IDLE)
  const loadRef = useRef(load)

  useEffect(() => {
    loadRef.current = load
  }, [load])

  useEffect(() => {
    if (key == null) return undefined
    let active = true

    loadRef.current()
      .then((data) => {
        if (active) setState({ key, data, error: null, attempt })
      })
      .catch((error) => {
        if (!active) return
        setState((current) =>
          current.key === key
            ? { ...current, error, attempt }
            : { key, data: null, error, attempt },
        )
      })

    return () => {
      active = false
    }
  }, [key, version, attempt])

  const retry = useCallback(() => setAttempt((current) => current + 1), [])

  const current = key != null && state.key === key
  const data = current ? state.data : null
  const error = current ? state.error : null

  return {
    data,
    error,
    loading: key != null && data == null && error == null,
    retrying: error != null && state.attempt < attempt,
    retry,
  }
}
