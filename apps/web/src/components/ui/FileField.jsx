import { Paperclip } from 'lucide-react'
import { useCallback, useEffect, useId, useRef } from 'react'
import Spinner from './Spinner.jsx'

const ACTION_CLASS =
  'h-11 shrink-0 rounded-full bg-card px-3.5 text-[13px] font-semibold disabled:cursor-not-allowed disabled:text-ink-disabled'

export default function FileField({
  label,
  accept,
  fileName,
  onSelect,
  onRemove,
  replaceable = false,
  preparing = false,
  preparingLabel,
  disabled = false,
  error,
  ref,
  children,
}) {
  const id = useId()
  const inputRef = useRef(null)
  const controlRef = useRef(null)
  const refocus = useRef(false)
  const messageId = `${id}-message`
  const describedBy = error ? messageId : undefined
  const state = preparing ? 'preparing' : fileName ? 'file' : 'empty'

  const setControl = useCallback(
    (element) => {
      controlRef.current = element
      if (typeof ref === 'function') ref(element)
      else if (ref) ref.current = element
    },
    [ref],
  )

  useEffect(() => {
    if (!refocus.current) return
    const control = controlRef.current
    if (!control || control.disabled) return
    if (state !== 'preparing') refocus.current = false
    control.focus()
  }, [state, fileName, error])

  const pick = () => {
    if (disabled || preparing) return
    inputRef.current?.click()
  }

  const handleChange = (event) => {
    const selected = event.target.files?.[0] ?? null
    event.target.value = ''
    if (!selected) return
    refocus.current = true
    onSelect(selected)
  }

  const remove = () => {
    refocus.current = true
    onRemove()
  }

  const border = error ? 'border-2 border-danger' : 'border border-dashed border-field'

  return (
    <div className="flex flex-col gap-1.5">
      <span id={`${id}-label`} className="text-xs font-semibold">
        {label}
      </span>
      <input
        ref={inputRef}
        type="file"
        accept={accept}
        onChange={handleChange}
        tabIndex={-1}
        aria-hidden="true"
        className="hidden"
      />
      {state === 'preparing' && (
        <button
          ref={setControl}
          type="button"
          aria-disabled="true"
          aria-labelledby={`${id}-label ${id}-status`}
          onClick={(event) => event.preventDefault()}
          className="flex min-h-16 cursor-progress items-center justify-center gap-2 rounded-field border border-dashed border-field bg-frame px-3 py-2 text-[13px] text-ink-muted"
        >
          <Spinner size={16} />
          <span id={`${id}-status`}>{preparingLabel}</span>
        </button>
      )}
      {state === 'file' && (
        <div
          className={`flex items-center justify-between gap-2 rounded-field bg-frame py-1.5 pr-1.5 pl-3.5 ${error ? border : ''}`}
        >
          <span className="flex min-w-0 items-center gap-2 text-[13px]">
            <Paperclip size={16} className="shrink-0" aria-hidden="true" />
            <span className="truncate">{fileName}</span>
          </span>
          <span className="flex shrink-0 gap-1">
            {replaceable && (
              <button
                ref={setControl}
                type="button"
                onClick={pick}
                disabled={disabled}
                aria-describedby={describedBy}
                className={`${ACTION_CLASS} text-ink`}
              >
                Trocar
              </button>
            )}
            <button
              ref={replaceable ? undefined : setControl}
              type="button"
              onClick={remove}
              disabled={disabled}
              aria-describedby={describedBy}
              className={`${ACTION_CLASS} text-danger`}
            >
              Remover
            </button>
          </span>
        </div>
      )}
      {state === 'empty' && (
        <button
          ref={setControl}
          type="button"
          onClick={pick}
          disabled={disabled}
          aria-labelledby={`${id}-label ${id}-hint`}
          aria-describedby={describedBy}
          className={`min-h-16 rounded-field bg-frame px-3 py-2 text-[13px] text-ink-muted disabled:cursor-not-allowed ${border}`}
        >
          <span id={`${id}-hint`}>{children}</span>
        </button>
      )}
      {error && (
        <span id={messageId} role="alert" className="text-[13px] font-semibold text-danger">
          {error}
        </span>
      )}
    </div>
  )
}
