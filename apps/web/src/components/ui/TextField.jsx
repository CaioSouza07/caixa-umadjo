import { useId } from 'react'

const sizes = {
  md: 'h-12 rounded-field px-3.5 text-base',
  lg: 'h-14 rounded-2xl px-4 text-2xl font-medium',
}

export default function TextField({
  label,
  error,
  hint,
  endAdornment,
  describedBy,
  ref,
  size = 'md',
  className = '',
  inputClassName = '',
  ...props
}) {
  const id = useId()
  const messageId = `${id}-message`
  const hasMessage = Boolean(error || hint)
  const describedByIds = [hasMessage ? messageId : null, describedBy].filter(Boolean).join(' ')

  return (
    <div className={`flex flex-col gap-1.5 ${className}`}>
      <label htmlFor={id} className="text-xs font-semibold">
        {label}
      </label>
      <div className="relative">
        <input
          id={id}
          ref={ref}
          aria-invalid={error ? 'true' : undefined}
          aria-describedby={describedByIds || undefined}
          className={`box-border w-full bg-card text-ink ${sizes[size]} ${
            error ? 'border-2 border-danger' : 'border border-field'
          } ${endAdornment ? 'pr-13' : ''} ${inputClassName}`}
          {...props}
        />
        {endAdornment && (
          <div className="absolute inset-y-0 right-1.5 flex items-center">{endAdornment}</div>
        )}
      </div>
      {hasMessage && (
        <span
          id={messageId}
          role={error ? 'alert' : undefined}
          className={error ? 'text-[13px] font-semibold text-danger' : 'text-xs text-ink-muted'}
        >
          {error || hint}
        </span>
      )}
    </div>
  )
}
