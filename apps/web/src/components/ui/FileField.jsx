import { Paperclip } from 'lucide-react'
import { useId, useRef } from 'react'

export default function FileField({
  label,
  accept,
  capture,
  file,
  onChange,
  error,
  ref,
  children,
}) {
  const id = useId()
  const inputRef = useRef(null)
  const messageId = `${id}-message`

  const pick = () => inputRef.current?.click()

  const handleChange = (event) => {
    const selected = event.target.files?.[0] ?? null
    event.target.value = ''
    if (selected) onChange(selected)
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
        capture={capture}
        onChange={handleChange}
        tabIndex={-1}
        aria-hidden="true"
        className="hidden"
      />
      {file ? (
        <div
          className={`flex items-center justify-between gap-2 rounded-field bg-frame py-1.5 pr-1.5 pl-3.5 ${error ? border : ''}`}
        >
          <span className="flex min-w-0 items-center gap-2 text-[13px]">
            <Paperclip size={16} className="shrink-0" aria-hidden="true" />
            <span className="truncate">{file.name}</span>
          </span>
          <button
            ref={ref}
            type="button"
            onClick={() => onChange(null)}
            aria-describedby={error ? messageId : undefined}
            className="h-11 shrink-0 rounded-full bg-card px-3.5 text-[13px] font-semibold text-danger"
          >
            Remover
          </button>
        </div>
      ) : (
        <button
          ref={ref}
          type="button"
          onClick={pick}
          aria-labelledby={`${id}-label ${id}-hint`}
          aria-describedby={error ? messageId : undefined}
          className={`min-h-16 rounded-field bg-frame px-3 py-2 text-[13px] text-ink-muted ${border}`}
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
