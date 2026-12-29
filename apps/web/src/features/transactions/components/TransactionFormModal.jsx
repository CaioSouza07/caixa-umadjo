import { Controller } from 'react-hook-form'
import Alert from '../../../components/ui/Alert.jsx'
import Button from '../../../components/ui/Button.jsx'
import FileField from '../../../components/ui/FileField.jsx'
import Modal from '../../../components/ui/Modal.jsx'
import SegmentedControl from '../../../components/ui/SegmentedControl.jsx'
import TextField from '../../../components/ui/TextField.jsx'
import { useTransactionForm } from '../hooks/useTransactionForm.js'
import { RECEIPT_ACCEPT } from '../utils/receipt.js'

const FORM_ID = 'transaction-form'

const TYPE_OPTIONS = [
  {
    value: 'IN',
    tone: 'success',
    label: (
      <>
        Entrada <span aria-hidden="true">↑</span>
      </>
    ),
  },
  {
    value: 'OUT',
    tone: 'danger',
    label: (
      <>
        Saída <span aria-hidden="true">↓</span>
      </>
    ),
  },
]

function submitLabel(type, { submitting, uploading, editing }) {
  if (uploading) return 'Enviando comprovante…'
  if (submitting) return 'Salvando…'
  if (editing) return 'Salvar alterações'
  return type === 'OUT' ? 'Registrar saída' : 'Registrar entrada'
}

export default function TransactionFormModal({ transaction, onClose }) {
  const {
    editing,
    field,
    control,
    type,
    today,
    errors,
    formError,
    clearFormError,
    submitting,
    uploading,
    onSubmit,
    receiptField,
  } = useTransactionForm({ transaction, onSaved: onClose })

  return (
    <Modal
      title={editing ? 'Editar lançamento' : 'Novo lançamento'}
      onClose={onClose}
      dismissible={!submitting}
      footer={
        <div className="grid grid-cols-[1fr_2fr] gap-2 desktop:flex desktop:justify-end">
          <Button variant="secondary" size="lg" onClick={onClose} disabled={submitting}>
            Cancelar
          </Button>
          <Button
            type="submit"
            form={FORM_ID}
            size="lg"
            loading={submitting}
            disabled={receiptField.preparing}
          >
            {submitLabel(type, { submitting, uploading, editing })}
          </Button>
        </div>
      }
    >
      <form id={FORM_ID} onSubmit={onSubmit} noValidate className="flex flex-col gap-4">
        <Alert>{formError}</Alert>
        <Controller
          name="type"
          control={control}
          render={({ field: typeField }) => (
            <SegmentedControl
              label="Tipo de lançamento"
              options={TYPE_OPTIONS}
              value={typeField.value}
              onChange={(value) => {
                clearFormError()
                typeField.onChange(value)
              }}
              ref={typeField.ref}
            />
          )}
        />
        <TextField
          label="Valor (R$)"
          size="lg"
          inputMode="decimal"
          autoComplete="off"
          placeholder="0,00"
          data-autofocus
          inputClassName="text-right tabular-nums"
          error={errors.amount?.message}
          {...field('amount')}
        />
        <TextField
          label="Descrição"
          autoComplete="off"
          placeholder="Ex.: Oferta do culto de jovens"
          error={errors.description?.message}
          {...field('description')}
        />
        <TextField
          label="Data"
          type="date"
          max={today}
          error={errors.date?.message}
          {...field('date')}
        />
        <FileField
          label="Comprovante"
          accept={RECEIPT_ACCEPT}
          preparingLabel="Preparando imagem…"
          disabled={submitting}
          {...receiptField}
        >
          Tirar foto ou <strong className="text-ink">escolher arquivo</strong> · PDF, JPG ou PNG
        </FileField>
      </form>
    </Modal>
  )
}
