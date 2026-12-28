import { useState } from 'react'
import Alert from '../../../components/ui/Alert.jsx'
import Button from '../../../components/ui/Button.jsx'
import Modal from '../../../components/ui/Modal.jsx'
import Pill from '../../../components/ui/Pill.jsx'
import { currentMonth, monthKey, parseMonthKey } from '../../../lib/date.js'
import { formatMonthLong } from '../../../lib/format.js'
import {
  formatMonthCount,
  formatPeriod,
  monthsInPeriod,
  PERIOD_PRESETS,
  samePeriod,
  validatePeriod,
  yearOptions,
} from '../utils/period.js'

const FORM_ID = 'period-picker-form'
const MONTHS = Array.from({ length: 12 }, (_, index) => index + 1)
const SELECT_CLASS =
  'box-border h-12 w-full min-w-0 rounded-field border border-field bg-card px-3 text-base text-ink'

function MonthYearFields({ legend, edge, value, years, onChange }) {
  const { year, month } = parseMonthKey(value)

  return (
    <fieldset className="m-0 flex min-w-0 flex-col gap-1.5 border-0 p-0">
      <legend className="mb-1.5 p-0 text-xs font-semibold">{legend}</legend>
      <div className="grid grid-cols-[3fr_2fr] gap-2">
        <select
          aria-label={`Mês ${edge}`}
          value={month}
          onChange={(event) => onChange(monthKey(year, Number(event.target.value)))}
          className={SELECT_CLASS}
        >
          {MONTHS.map((option) => (
            <option key={option} value={option}>
              {formatMonthLong(option)}
            </option>
          ))}
        </select>
        <select
          aria-label={`Ano ${edge}`}
          value={year}
          onChange={(event) => onChange(monthKey(Number(event.target.value), month))}
          className={SELECT_CLASS}
        >
          {years.map((option) => (
            <option key={option} value={option}>
              {option}
            </option>
          ))}
        </select>
      </div>
    </fieldset>
  )
}

function selectionText(draft) {
  const label = formatPeriod(draft)
  if (draft.from > draft.to) return `Selecionado: ${label}`
  return `Selecionado: ${label} (${formatMonthCount(monthsInPeriod(draft))})`
}

export default function PeriodPickerModal({ value, onApply, onClose }) {
  const [current] = useState(() => currentMonth())
  const [draft, setDraft] = useState(value)
  const [error, setError] = useState('')
  const years = yearOptions(current)

  const change = (next) => {
    setError('')
    setDraft(next)
  }

  const apply = (event) => {
    event.preventDefault()
    const message = validatePeriod(draft, current)
    if (message) {
      setError(message)
      return
    }
    onApply(draft)
    onClose()
  }

  return (
    <Modal
      title="Escolher período"
      onClose={onClose}
      footer={
        <div className="grid grid-cols-2 gap-2 desktop:flex desktop:justify-end">
          <Button variant="secondary" size="lg" onClick={onClose}>
            Cancelar
          </Button>
          <Button type="submit" form={FORM_ID} size="lg">
            Aplicar
          </Button>
        </div>
      }
    >
      <form id={FORM_ID} onSubmit={apply} noValidate className="flex flex-col gap-4">
        <div role="group" aria-label="Atalhos" className="flex flex-wrap gap-2">
          {PERIOD_PRESETS.map((preset) => {
            const range = preset.build(current)
            return (
              <Pill
                key={preset.id}
                pressed={samePeriod(range, draft)}
                onClick={() => change(range)}
              >
                {preset.label}
              </Pill>
            )
          })}
        </div>
        <MonthYearFields
          legend="De"
          edge="inicial"
          value={draft.from}
          years={years}
          onChange={(from) => change({ ...draft, from })}
        />
        <MonthYearFields
          legend="Até"
          edge="final"
          value={draft.to}
          years={years}
          onChange={(to) => change({ ...draft, to })}
        />
        <p aria-live="polite" className="m-0 text-[13px] text-ink-muted">
          {selectionText(draft)}
        </p>
        <Alert>{error}</Alert>
      </form>
    </Modal>
  )
}
