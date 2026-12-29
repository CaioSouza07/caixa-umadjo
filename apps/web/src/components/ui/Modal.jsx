import { X } from 'lucide-react'
import { useEffect, useId, useRef } from 'react'
import { createPortal } from 'react-dom'

const FOCUSABLE =
  'a[href], button:not([disabled]), input:not([disabled]):not([type="hidden"]):not([tabindex="-1"]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])'

const openModals = []

function focusableIn(container) {
  return [...container.querySelectorAll(FOCUSABLE)].filter(
    (element) => element.getClientRects().length > 0,
  )
}

const OVERLAY_SIZES = {
  md: 'items-end desktop:items-center desktop:p-4',
  sm: 'items-center p-4',
}

const DIALOG_SIZES = {
  md: 'max-h-[92vh] rounded-t-card desktop:max-h-full desktop:max-w-110 desktop:rounded-card',
  sm: 'max-h-full max-w-90 rounded-card',
}

export default function Modal({
  title,
  icon,
  subtitle,
  titleAction,
  onClose,
  footer,
  dismissible = true,
  size = 'md',
  closeButton = true,
  children,
}) {
  const titleId = useId()
  const dialogRef = useRef(null)
  const onCloseRef = useRef(onClose)
  const dismissibleRef = useRef(dismissible)
  const pointerDownOnOverlay = useRef(false)

  useEffect(() => {
    onCloseRef.current = onClose
    dismissibleRef.current = dismissible
  }, [onClose, dismissible])

  useEffect(() => {
    const previouslyFocused = document.activeElement
    const dialog = dialogRef.current
    const initial = dialog.querySelector('[data-autofocus]') ?? focusableIn(dialog)[0] ?? dialog
    initial.focus()

    const { overflow } = document.body.style
    document.body.style.overflow = 'hidden'

    const handleKeyDown = (event) => {
      if (event.defaultPrevented || openModals[openModals.length - 1] !== dialog) return

      if (event.key === 'Escape') {
        event.preventDefault()
        if (dismissibleRef.current) onCloseRef.current()
        return
      }
      if (event.key !== 'Tab') return

      const elements = focusableIn(dialog)
      if (elements.length === 0) {
        event.preventDefault()
        return
      }
      const first = elements[0]
      const last = elements[elements.length - 1]
      const active = document.activeElement
      const outside = !dialog.contains(active)

      if (event.shiftKey && (active === first || outside)) {
        event.preventDefault()
        last.focus()
      } else if (!event.shiftKey && (active === last || outside)) {
        event.preventDefault()
        first.focus()
      }
    }

    openModals.push(dialog)
    document.addEventListener('keydown', handleKeyDown)

    return () => {
      document.removeEventListener('keydown', handleKeyDown)
      openModals.splice(openModals.indexOf(dialog), 1)
      document.body.style.overflow = overflow
      if (previouslyFocused instanceof HTMLElement && previouslyFocused.isConnected) {
        previouslyFocused.focus()
      }
    }
  }, [])

  return createPortal(
    <div
      className={`fixed inset-0 z-30 flex justify-center bg-ink/40 print:hidden ${OVERLAY_SIZES[size]}`}
      onMouseDown={(event) => {
        pointerDownOnOverlay.current = event.target === event.currentTarget
      }}
      onClick={(event) => {
        if (dismissible && pointerDownOnOverlay.current && event.target === event.currentTarget) {
          onClose()
        }
        pointerDownOnOverlay.current = false
      }}
    >
      <div
        ref={dialogRef}
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        tabIndex={-1}
        className={`box-border flex w-full flex-col overflow-hidden bg-card shadow-overlay outline-none ${DIALOG_SIZES[size]}`}
      >
        <div className="flex min-h-0 flex-col gap-4 overflow-y-auto px-5 pt-5 pb-4 desktop:px-6 desktop:pt-6">
          {size === 'md' && (
            <span
              aria-hidden="true"
              className="-mt-2 h-1 w-10 shrink-0 self-center rounded-full bg-line desktop:hidden"
            />
          )}
          <div className="flex items-center justify-between gap-3">
            <div className="flex min-w-0 items-center gap-3">
              {icon}
              <div className="flex min-w-0 flex-col">
                <div className="flex min-w-0 items-center gap-1.5">
                  <h2 id={titleId} className="m-0 min-w-0 text-xl leading-7 font-semibold break-words">
                    {title}
                  </h2>
                  {titleAction}
                </div>
                {subtitle && <p className="m-0 text-[13px] text-ink-muted">{subtitle}</p>}
              </div>
            </div>
            {closeButton && (
              <button
                type="button"
                onClick={onClose}
                disabled={!dismissible}
                aria-label="Fechar"
                className="flex size-11 shrink-0 items-center justify-center rounded-full bg-chip text-ink hover:opacity-85 disabled:cursor-not-allowed disabled:text-ink-disabled disabled:hover:opacity-100"
              >
                <X size={20} aria-hidden="true" />
              </button>
            )}
          </div>
          {children}
        </div>
        {footer && (
          <div
            className={`shrink-0 bg-card px-5 pt-3 desktop:px-6 desktop:pb-6 ${
              size === 'sm' ? 'pb-5' : 'pb-[calc(20px+env(safe-area-inset-bottom))] shadow-sheet desktop:shadow-none'
            }`}
          >
            {footer}
          </div>
        )}
      </div>
    </div>,
    document.body,
  )
}
