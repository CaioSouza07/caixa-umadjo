import { X } from 'lucide-react'
import { useEffect, useId, useRef } from 'react'
import { createPortal } from 'react-dom'

const FOCUSABLE =
  'a[href], button:not([disabled]), input:not([disabled]):not([type="hidden"]):not([tabindex="-1"]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])'

function focusableIn(container) {
  return [...container.querySelectorAll(FOCUSABLE)].filter(
    (element) => element.getClientRects().length > 0,
  )
}

export default function Modal({ title, onClose, footer, children }) {
  const titleId = useId()
  const dialogRef = useRef(null)
  const onCloseRef = useRef(onClose)
  const pointerDownOnOverlay = useRef(false)

  useEffect(() => {
    onCloseRef.current = onClose
  }, [onClose])

  useEffect(() => {
    const previouslyFocused = document.activeElement
    const dialog = dialogRef.current
    const initial = dialog.querySelector('[data-autofocus]') ?? focusableIn(dialog)[0] ?? dialog
    initial.focus()

    const { overflow } = document.body.style
    document.body.style.overflow = 'hidden'

    return () => {
      document.body.style.overflow = overflow
      if (previouslyFocused instanceof HTMLElement && previouslyFocused.isConnected) {
        previouslyFocused.focus()
      }
    }
  }, [])

  const handleKeyDown = (event) => {
    if (event.key === 'Escape') {
      event.stopPropagation()
      onCloseRef.current()
      return
    }
    if (event.key !== 'Tab') return

    const elements = focusableIn(dialogRef.current)
    if (elements.length === 0) {
      event.preventDefault()
      return
    }
    const first = elements[0]
    const last = elements[elements.length - 1]
    const active = document.activeElement

    if (event.shiftKey && (active === first || !dialogRef.current.contains(active))) {
      event.preventDefault()
      last.focus()
    } else if (!event.shiftKey && (active === last || !dialogRef.current.contains(active))) {
      event.preventDefault()
      first.focus()
    }
  }

  return createPortal(
    <div
      className="fixed inset-0 z-30 flex items-end justify-center bg-ink/40 desktop:items-center desktop:p-4"
      onMouseDown={(event) => {
        pointerDownOnOverlay.current = event.target === event.currentTarget
      }}
      onClick={(event) => {
        if (pointerDownOnOverlay.current && event.target === event.currentTarget) onClose()
        pointerDownOnOverlay.current = false
      }}
    >
      <div
        ref={dialogRef}
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        tabIndex={-1}
        onKeyDown={handleKeyDown}
        className="box-border flex max-h-[92vh] w-full flex-col overflow-hidden rounded-t-card bg-card shadow-overlay outline-none desktop:max-h-full desktop:max-w-110 desktop:rounded-card"
      >
        <div className="flex min-h-0 flex-col gap-4 overflow-y-auto px-5 pt-5 pb-4 desktop:px-6 desktop:pt-6">
          <span
            aria-hidden="true"
            className="-mt-2 h-1 w-10 shrink-0 self-center rounded-full bg-line desktop:hidden"
          />
          <div className="flex items-center justify-between gap-3">
            <h2 id={titleId} className="m-0 text-xl leading-7 font-semibold">
              {title}
            </h2>
            <button
              type="button"
              onClick={onClose}
              aria-label="Fechar"
              className="flex size-11 shrink-0 items-center justify-center rounded-full bg-chip text-ink hover:opacity-85"
            >
              <X size={20} aria-hidden="true" />
            </button>
          </div>
          {children}
        </div>
        {footer && (
          <div className="shrink-0 bg-card px-5 pt-3 pb-[calc(20px+env(safe-area-inset-bottom))] shadow-sheet desktop:px-6 desktop:pb-6 desktop:shadow-none">
            {footer}
          </div>
        )}
      </div>
    </div>,
    document.body,
  )
}
