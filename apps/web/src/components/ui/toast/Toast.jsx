import { Check, CircleAlert, Info, X } from 'lucide-react'
import { useCallback, useEffect, useRef } from 'react'

const DURATION = 4000
const DURATION_WITH_ACTION = 7000
const DURATION_AFTER_HOVER = 3000

const variants = {
  success: { className: 'bg-success', Icon: Check },
  neutral: { className: 'bg-brand', Icon: Info },
  error: { className: 'bg-danger', Icon: CircleAlert },
}

export default function Toast({ toast, onDismiss }) {
  const timer = useRef(null)
  const hovered = useRef(false)
  const focused = useRef(false)
  const { id, message, variant, action } = toast
  const { className, Icon } = variants[variant] ?? variants.neutral

  const schedule = useCallback(
    (ms) => {
      clearTimeout(timer.current)
      timer.current = setTimeout(() => onDismiss(id), ms)
    },
    [id, onDismiss],
  )

  const track = (flag, value) => {
    flag.current = value
    if (hovered.current || focused.current) clearTimeout(timer.current)
    else schedule(DURATION_AFTER_HOVER)
  }

  useEffect(() => {
    schedule(action ? DURATION_WITH_ACTION : DURATION)
    return () => clearTimeout(timer.current)
  }, [action, schedule])

  return (
    <div
      onMouseEnter={() => track(hovered, true)}
      onMouseLeave={() => track(hovered, false)}
      onFocus={() => track(focused, true)}
      onBlur={(event) => {
        if (!event.currentTarget.contains(event.relatedTarget)) track(focused, false)
      }}
      className={`pointer-events-auto box-border flex w-full items-center gap-2.5 rounded-2xl py-2.5 pr-2 pl-3.5 text-sm font-medium text-on-brand shadow-overlay motion-safe:animate-toast-in desktop:w-max desktop:max-w-105 ${className}`}
    >
      <span className="flex size-5.5 shrink-0 items-center justify-center rounded-full bg-on-brand/20">
        <Icon size={13} strokeWidth={3} aria-hidden="true" />
      </span>
      <span className="min-w-0 flex-1">{message}</span>
      {action && (
        <button
          type="button"
          onClick={action.onClick}
          className="h-9 shrink-0 rounded-full bg-on-brand/20 px-3 text-[13px] font-semibold text-on-brand"
        >
          {action.label}
        </button>
      )}
      <button
        type="button"
        onClick={() => onDismiss(id)}
        aria-label="Fechar aviso"
        className="flex size-9 shrink-0 items-center justify-center rounded-full text-on-brand hover:bg-on-brand/20"
      >
        <X size={16} aria-hidden="true" />
      </button>
    </div>
  )
}
