import { useEffect, useRef } from 'react'

export function useFocusAfterRecovery(error) {
  const hadError = useRef(Boolean(error))

  useEffect(() => {
    if (hadError.current && !error) {
      const active = document.activeElement
      if (!active || active === document.body) document.querySelector('main')?.focus()
    }
    hadError.current = Boolean(error)
  }, [error])
}
