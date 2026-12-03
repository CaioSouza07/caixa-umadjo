const tones = {
  default: 'text-ink',
  success: 'text-success',
  danger: 'text-danger',
}

export default function SegmentedControl({ label, options, value, onChange, ref, className = '' }) {
  return (
    <div
      role="group"
      aria-label={label}
      className={`grid gap-1 rounded-full bg-chip p-1 ${className}`}
      style={{ gridTemplateColumns: `repeat(${options.length}, minmax(0, 1fr))` }}
    >
      {options.map((option, index) => {
        const selected = option.value === value
        return (
          <button
            key={option.value}
            ref={index === 0 ? ref : undefined}
            type="button"
            aria-pressed={selected}
            onClick={() => onChange(option.value)}
            className={`flex h-11 items-center justify-center gap-1 rounded-full text-sm font-semibold transition-colors ${
              selected
                ? `bg-card shadow-sm ${tones[option.tone ?? 'default']}`
                : 'text-ink-muted hover:text-ink'
            }`}
          >
            {option.label}
          </button>
        )
      })}
    </div>
  )
}
