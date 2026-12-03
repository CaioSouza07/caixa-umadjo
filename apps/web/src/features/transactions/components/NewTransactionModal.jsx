import { Controller } from 'react-hook-form'
import Button from '../../../components/ui/Button.jsx'
import FileField from '../../../components/ui/FileField.jsx'
import Modal from '../../../components/ui/Modal.jsx'
import SegmentedControl from '../../../components/ui/SegmentedControl.jsx'
import TextField from '../../../components/ui/TextField.jsx'
import { useTransactionForm } from '../hooks/useTransactionForm.js'
import { RECEIPT_TYPES } from '../schemas/transactionSchema.js'

const FORM_ID = 'new-transaction-form'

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

export default function NewTransactionModal({ onClose }) {
  const { register, control, type, today, errors, onSubmit } = useTransactionForm({
    onSaved: onClose,
  })

  return (
    <Modal
      title="Novo lançamento"
      onClose={onClose}
      footer={
        <div className="grid grid-cols-[1fr_2fr] gap-2 desktop:flex desktop:justify-end">
          <Button variant="secondary" size="lg" onClick={onClose}>
            Cancelar
          </Button>
          <Button type="submit" form={FORM_ID} size="lg">
            {type === 'OUT' ? 'Registrar saída' : 'Registrar entrada'}
          </Button>
        </div>
      }
    >
      <form id={FORM_ID} onSubmit={onSubmit} noValidate className="flex flex-col gap-4">
        <Controller
          name="type"
          control={control}
          render={({ field }) => (
            <SegmentedControl
              label="Tipo de lançamento"
              options={TYPE_OPTIONS}
              value={field.value}
              onChange={field.onChange}
              ref={field.ref}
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
          {...register('amount')}
        />
        <TextField
          label="Descrição"
          autoComplete="off"
          placeholder="Ex.: Oferta do culto de jovens"
          error={errors.description?.message}
          {...register('description')}
        />
        <TextField
          label="Data"
          type="date"
          max={today}
          error={errors.date?.message}
          {...register('date')}
        />
        <Controller
          name="receipt"
          control={control}
          render={({ field }) => (
            <FileField
              label="Comprovante"
              accept={RECEIPT_TYPES.join(',')}
              file={field.value}
              onChange={field.onChange}
              ref={field.ref}
              error={errors.receipt?.message}
            >
              Tirar foto ou <strong className="text-ink">escolher arquivo</strong>
              <br />
              PDF, JPG ou PNG
            </FileField>
          )}
        />
      </form>
    </Modal>
  )
}
