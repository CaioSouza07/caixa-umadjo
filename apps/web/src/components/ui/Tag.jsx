const tones = {
  owed: 'bg-owed-soft text-owed',
  success: 'bg-success-soft text-success',
  neutral: 'bg-chip text-ink-muted',
}

export default function Tag({ tone = 'neutral', className = '', children }) {
  return (
    <span
      className={`inline-flex shrink-0 items-center rounded-full px-2 py-0.5 text-[11px] leading-4 font-semibold whitespace-nowrap ${tones[tone]} ${className}`}
    >
      {children}
    </span>
  )
}
