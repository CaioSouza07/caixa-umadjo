import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import { useToast } from '../../../components/ui/toast/useToast.js'
import { todayISO } from '../../../lib/date.js'
import { formatBRL, formatDecimalBR } from '../../../lib/format.js'
import { transactionSchema } from '../schemas/transactionSchema.js'
import { mapApiError } from '../utils/formErrors.js'
import { singleUseAction, toTransactionData } from '../utils/transaction.js'
import { useTransactions } from './useTransactions.js'

function defaultValues(transaction) {
  if (!transaction) return { type: 'IN', amount: '', description: '', date: todayISO() }
  return {
    type: transaction.type,
    amount: formatDecimalBR(transaction.amountCents),
    description: transaction.description,
    date: transaction.date,
  }
}

export function useTransactionForm({ transaction, onSaved }) {
  const { create, update, remove } = useTransactions()
  const { show } = useToast()
  const [formError, setFormError] = useState('')
  const editing = Boolean(transaction)

  const { register, control, handleSubmit, setError, setFocus, formState } = useForm({
    resolver: zodResolver(transactionSchema),
    defaultValues: defaultValues(transaction),
  })

  const undo = async (action, message) => {
    try {
      await action()
      show({ message, variant: 'neutral' })
    } catch {
      show({ message: 'Não foi possível desfazer.', variant: 'error' })
    }
  }

  const save = (data) => (editing ? update(transaction.id, data) : create(data))

  const notify = (saved, data) => {
    if (editing) {
      const previous = toTransactionData(transaction)
      show({
        message: 'Lançamento atualizado.',
        variant: 'success',
        action: singleUseAction('Desfazer', () =>
          undo(() => update(transaction.id, previous), 'Alteração desfeita.'),
        ),
      })
      return
    }
    show({
      message: `${data.type === 'IN' ? 'Entrada' : 'Saída'} de ${formatBRL(data.amountCents)} registrada.`,
      variant: 'success',
      action: singleUseAction('Desfazer', () => undo(() => remove(saved.id), 'Lançamento desfeito.')),
    })
  }

  const onSubmit = handleSubmit(async ({ type, amount, description, date }) => {
    setFormError('')
    const data = { date, description, type, amountCents: amount }
    let saved
    try {
      saved = await save(data)
    } catch (error) {
      const { fieldErrors, formError: message } = mapApiError(error)
      fieldErrors.forEach(({ field, message: fieldMessage }) =>
        setError(field, { message: fieldMessage }),
      )
      setFormError(message)
      if (fieldErrors.length > 0) setFocus(fieldErrors[0].field)
      return
    }

    onSaved()
    notify(saved, data)
  })

  const clearFormError = () => setFormError('')
  const field = (name) => register(name, { onChange: clearFormError })
  const type = useWatch({ control, name: 'type' })

  return {
    editing,
    field,
    control,
    type,
    today: todayISO(),
    errors: formState.errors,
    formError,
    clearFormError,
    submitting: formState.isSubmitting,
    onSubmit,
  }
}
