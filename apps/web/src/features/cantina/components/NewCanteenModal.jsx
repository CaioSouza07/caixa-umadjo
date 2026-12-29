import { Plus, X } from 'lucide-react'
import Alert from '../../../components/ui/Alert.jsx'
import Button from '../../../components/ui/Button.jsx'
import InfoButton from '../../../components/ui/InfoButton.jsx'
import Modal from '../../../components/ui/Modal.jsx'
import TextField from '../../../components/ui/TextField.jsx'
import { formatBRL } from '../../../lib/format.js'
import { useNewCanteenForm } from '../hooks/useNewCanteenForm.js'
import { MAX_TEXT_LENGTH } from '../utils/canteenForm.js'
import { SAVE_HELP } from '../utils/helpTexts.js'
import FiadoFields from './FiadoFields.jsx'

const FORM_ID = 'new-canteen-form'

function DraftList({ drafts, listRef, disabled, onRemove }) {
  if (drafts.length === 0) return null

  return (
    <ul ref={listRef} className="m-0 flex list-none flex-col gap-1.5 p-0">
      {drafts.map((draft) => {
        const errorId = `draft-error-${draft.key}`
        return (
          <li key={draft.key} className="flex flex-col gap-1 rounded-field bg-frame py-1.5 pr-1.5 pl-3">
            <div className="flex items-center gap-2">
              <span className="flex min-w-0 flex-1 flex-col">
                <span className="truncate text-[13px] font-semibold">{draft.debtorName}</span>
                {draft.description && (
                  <span className="truncate text-xs text-ink-muted">{draft.description}</span>
                )}
              </span>
              <span className="text-[13px] font-semibold whitespace-nowrap tabular-nums">
                {formatBRL(draft.amountCents)}
              </span>
              <button
                type="button"
                data-remove-draft
                disabled={disabled}
                onClick={() => onRemove(draft.key)}
                aria-label={`Remover fiado de ${draft.debtorName}`}
                aria-describedby={draft.error ? errorId : undefined}
                className="flex size-10 shrink-0 items-center justify-center rounded-full text-ink-muted hover:bg-chip hover:text-ink disabled:cursor-not-allowed max-desktop:size-11"
              >
                <X size={18} aria-hidden="true" />
              </button>
            </div>
            {draft.error && (
              <span id={errorId} role="alert" className="pr-2 text-[13px] font-semibold text-danger">
                {draft.error}
              </span>
            )}
          </li>
        )
      })}
    </ul>
  )
}

function SummaryRow({ label, cents, strong }) {
  return (
    <div className="flex items-center justify-between gap-3">
      <dt className={strong ? 'font-semibold' : 'text-ink-muted'}>{label}</dt>
      <dd className={`m-0 tabular-nums ${strong ? 'text-base font-semibold' : 'font-medium'}`}>
        {formatBRL(cents)}
      </dd>
    </div>
  )
}

export default function NewCanteenModal({ onClose }) {
  const form = useNewCanteenForm({ onSaved: onClose })
  const { fields, errors, refs, totals, submitting } = form
  const { name: nameRef, date: dateRef, received: receivedRef, addButton: addButtonRef } = refs

  return (
    <Modal
      title="Nova cantina"
      titleAction={<InfoButton {...SAVE_HELP} />}
      onClose={onClose}
      dismissible={!submitting}
      footer={
        <div className="grid grid-cols-[1fr_2fr] gap-2 desktop:flex desktop:justify-end">
          <Button variant="secondary" size="lg" onClick={onClose} disabled={submitting}>
            Cancelar
          </Button>
          <Button type="submit" form={FORM_ID} size="lg" loading={submitting} keepFocusWhileLoading>
            {submitting ? 'Salvando…' : 'Salvar cantina'}
          </Button>
        </div>
      }
    >
      <form id={FORM_ID} onSubmit={form.submit} noValidate className="flex flex-col gap-4">
        <Alert>{form.formError}</Alert>
        <div className="grid grid-cols-[minmax(0,1fr)_minmax(0,9.5rem)] gap-2">
          <TextField
            ref={nameRef}
            label="Evento"
            autoComplete="off"
            maxLength={MAX_TEXT_LENGTH}
            data-autofocus
            disabled={submitting}
            error={errors.name}
            value={fields.name}
            onChange={(event) => form.setField('name', event.target.value)}
          />
          <TextField
            ref={dateRef}
            label="Data"
            type="date"
            max={form.today}
            disabled={submitting}
            error={errors.date}
            value={fields.date}
            onChange={(event) => form.setField('date', event.target.value)}
          />
        </div>
        <TextField
          ref={receivedRef}
          label="Valor total recebido (R$)"
          inputMode="decimal"
          autoComplete="off"
          placeholder="0,00"
          inputClassName="text-right tabular-nums"
          disabled={submitting}
          error={errors.received}
          value={fields.received}
          onChange={(event) => form.setField('received', event.target.value)}
        />
        <section aria-labelledby="new-canteen-fiados" className="flex flex-col gap-3 rounded-field border border-line p-3">
          <div className="flex items-center justify-between gap-2">
            <h3 id="new-canteen-fiados" className="m-0 text-sm font-semibold">
              Fiados desta cantina
            </h3>
            <span className="text-sm font-semibold text-owed tabular-nums">
              {formatBRL(totals.fiadosCents)}
            </span>
          </div>
          <DraftList
            drafts={form.drafts}
            listRef={form.draftsRef}
            disabled={submitting}
            onRemove={form.removeDraft}
          />
          <FiadoFields
            values={form.fiado.values}
            errors={form.fiado.errors}
            refs={form.fiado.refs}
            onChange={form.fiado.onChange}
            onEnter={form.addDraft}
            disabled={submitting}
          />
          {errors.pendingFiado && (
            <span id="pending-fiado-error" role="alert" className="text-[13px] font-semibold text-danger">
              {errors.pendingFiado}
            </span>
          )}
          <Button
            ref={addButtonRef}
            variant="secondary"
            onClick={form.addDraft}
            disabled={submitting}
            aria-describedby={errors.pendingFiado ? 'pending-fiado-error' : undefined}
          >
            <Plus size={18} aria-hidden="true" />
            Adicionar à lista
          </Button>
        </section>
        <dl className="m-0 flex flex-col gap-1.5 rounded-field bg-frame px-4 py-3 text-sm">
          <SummaryRow label="Recebido" cents={totals.receivedCents} />
          <SummaryRow label="Fiados" cents={totals.fiadosCents} />
          <SummaryRow label="Total" cents={totals.totalCents} strong />
        </dl>
      </form>
    </Modal>
  )
}
