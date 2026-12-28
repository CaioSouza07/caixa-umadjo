export default function Pill({ pressed, onClick, children, className = '' }) {
  return (
    <button
      type="button"
      aria-pressed={pressed}
      onClick={onClick}
      className={`inline-flex h-9 shrink-0 items-center rounded-full px-3.5 text-[13px] font-semibold whitespace-nowrap transition-colors max-desktop:min-h-11 ${
        pressed ? 'bg-brand text-on-brand' : 'border border-line bg-card text-ink hover:bg-chip'
      } ${className}`}
    >
      {children}
    </button>
  )
}
