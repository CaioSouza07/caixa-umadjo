import { useId } from 'react'
import TextField from '../../../components/ui/TextField.jsx'
import { useDebtorSuggestions } from '../hooks/useDebtorSuggestions.js'
import { MAX_TEXT_LENGTH } from '../utils/canteenForm.js'
import { nameStatus, suggestionNote, suggestionsTitle } from '../utils/debtorName.js'

const STATUS_CLASS = {
  owes: 'rounded-field bg-info-soft px-3 py-2 text-info',
  listed: 'rounded-field bg-frame px-3 py-2 text-ink',
  pick: 'px-1 text-ink-muted',
  new: 'px-1 text-ink-muted',
}

function Suggestions({ name, items, disabled, onPick }) {
  const titleId = useId()
  if (items.length === 0) return null

  return (
    <div role="group" aria-labelledby={titleId} className="flex flex-col gap-1.5">
      <span id={titleId} className="text-xs font-semibold text-ink-muted">
        {suggestionsTitle(name)}
      </span>
      <div className="flex flex-wrap gap-1.5">
        {items.map((person) => (
          <button
            key={person.id}
            type="button"
            disabled={disabled}
            onClick={() => onPick(person)}
            className="flex min-h-11 flex-col items-start justify-center rounded-field border border-line bg-card px-3 py-1 text-left hover:bg-chip disabled:cursor-not-allowed desktop:min-h-10"
          >
            <span className="text-[13px] leading-4 font-semibold">{person.name}</span>
            <span
              className={`text-[11px] leading-3.5 tabular-nums ${
                person.openCents > 0 ? 'text-owed' : 'text-ink-muted'
              }`}
            >
              {suggestionNote(person)}
            </span>
          </button>
        ))}
      </div>
    </div>
  )
}

export default function FiadoFields({ values, errors = {}, onChange, refs, disabled, onEnter, autoFocus }) {
  const { debtorName: nameRef, description: descriptionRef, amount: amountRef } = refs
  const { items, settled } = useDebtorSuggestions(values.debtorName)
  const status = settled ? nameStatus(values.debtorName, items) : null

  const pick = (person) => {
    onChange('debtorName', person.name)
    descriptionRef.current?.focus()
  }

  const handleKeyDown = (event) => {
    if (!onEnter || event.key !== 'Enter' || event.nativeEvent.isComposing) return
    event.preventDefault()
    onEnter()
  }

  const field = (name) => ({
    value: values[name],
    onChange: (event) => onChange(name, event.target.value),
    onKeyDown: handleKeyDown,
    disabled,
    autoComplete: 'off',
  })

  return (
    <div className="flex flex-col gap-3">
      <TextField
        ref={nameRef}
        label="Nome"
        placeholder="Digite ou escolha abaixo"
        maxLength={MAX_TEXT_LENGTH}
        data-autofocus={autoFocus || undefined}
        error={errors.debtorName}
        {...field('debtorName')}
      />
      <Suggestions name={values.debtorName} items={items} disabled={disabled} onPick={pick} />
      <p aria-live="polite" className={`m-0 text-[13px] ${status ? STATUS_CLASS[status.kind] : 'sr-only'}`}>
        {status?.text ?? ''}
      </p>
      <div className="grid grid-cols-[minmax(0,1fr)_minmax(0,8.5rem)] gap-2">
        <TextField
          ref={descriptionRef}
          label="O que pegou"
          placeholder="Ex.: 2 salgados"
          maxLength={MAX_TEXT_LENGTH}
          error={errors.description}
          {...field('description')}
        />
        <TextField
          ref={amountRef}
          label="Valor (R$)"
          inputMode="decimal"
          placeholder="0,00"
          inputClassName="text-right tabular-nums"
          error={errors.amount}
          {...field('amount')}
        />
      </div>
    </div>
  )
}
