import { useCallback, useMemo, useRef, useState } from 'react'
import Toast from './Toast.jsx'
import { ToastContext } from './ToastContext.js'

export default function ToastProvider({ children }) {
  const [toast, setToast] = useState(null)
  const sequence = useRef(0)
  const regionRef = useRef(null)
  const returnFocusRef = useRef(null)

  const releaseFocus = useCallback(() => {
    const region = regionRef.current
    if (!region?.contains(document.activeElement)) return
    const target = returnFocusRef.current
    if (target?.isConnected && !region.contains(target)) target.focus()
    else document.querySelector('main')?.focus()
  }, [])

  const show = useCallback(
    ({ message, variant = 'success', action }) => {
      releaseFocus()
      sequence.current += 1
      setToast({ id: sequence.current, message, variant, action })
    },
    [releaseFocus],
  )

  const dismiss = useCallback(
    (id) => {
      releaseFocus()
      setToast((current) => (current?.id === id ? null : current))
    },
    [releaseFocus],
  )

  const rememberReturnFocus = (event) => {
    if (!regionRef.current?.contains(event.relatedTarget)) {
      returnFocusRef.current = event.relatedTarget
    }
  }

  const value = useMemo(() => ({ show }), [show])

  return (
    <ToastContext value={value}>
      {children}
      <div
        ref={regionRef}
        onFocus={rememberReturnFocus}
        role="status"
        aria-live="polite"
        className="pointer-events-none fixed inset-x-3 bottom-[calc(108px+env(safe-area-inset-bottom))] z-25 flex justify-end print:hidden desktop:inset-x-auto desktop:right-6 desktop:bottom-6"
      >
        {toast && <Toast key={toast.id} toast={toast} onDismiss={dismiss} />}
      </div>
    </ToastContext>
  )
}
