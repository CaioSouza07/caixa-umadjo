import { CalendarDays, ChevronDown } from 'lucide-react'
import { useState } from 'react'
import Button from '../../../components/ui/Button.jsx'
import { formatPeriod } from '../utils/period.js'
import PeriodPickerModal from './PeriodPickerModal.jsx'

const CHIP_CLASS =
  'inline-flex h-8 shrink-0 items-center gap-1 rounded-full border border-line bg-card px-3 text-xs whitespace-nowrap text-ink hover:bg-chip max-desktop:min-h-11'

export default function PeriodButton({ value, onChange, variant = 'chip', label, className = '' }) {
  const [open, setOpen] = useState(false)

  const content = (
    <>
      {label ?? (
        <>
          <span className="sr-only">Período: </span>
          {formatPeriod(value)}
        </>
      )}
      <ChevronDown size={variant === 'chip' ? 14 : 16} aria-hidden="true" />
    </>
  )

  return (
    <>
      {variant === 'chip' ? (
        <button
          type="button"
          aria-haspopup="dialog"
          onClick={() => setOpen(true)}
          className={`${CHIP_CLASS} ${className}`}
        >
          {content}
        </button>
      ) : (
        <Button
          variant="secondary"
          size="sm"
          aria-haspopup="dialog"
          onClick={() => setOpen(true)}
          className={className}
        >
          <CalendarDays size={16} aria-hidden="true" />
          {content}
        </Button>
      )}
      {open && (
        <PeriodPickerModal value={value} onApply={onChange} onClose={() => setOpen(false)} />
      )}
    </>
  )
}
