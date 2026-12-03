import { useCallback, useMemo, useRef, useState } from 'react'
import Toast from './Toast.jsx'
import { ToastContext } from './ToastContext.js'

export default function ToastProvider({ children }) {
  const [toast, setToast] = useState(null)
  const sequence = useRef(0)

  const show = useCallback(({ message, variant = 'success', action }) => {
    sequence.current += 1
    setToast({ id: sequence.current, message, variant, action })
  }, [])

  const dismiss = useCallback((id) => {
    setToast((current) => (current?.id === id ? null : current))
  }, [])

  const value = useMemo(() => ({ show }), [show])

  return (
    <ToastContext value={value}>
      {children}
      <div
        role="status"
        aria-live="polite"
        className="pointer-events-none fixed inset-x-3 bottom-[calc(108px+env(safe-area-inset-bottom))] z-40 flex justify-end desktop:inset-x-auto desktop:right-6 desktop:bottom-6"
      >
        {toast && <Toast key={toast.id} toast={toast} onDismiss={dismiss} />}
      </div>
    </ToastContext>
  )
}
