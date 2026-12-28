import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import { useToast } from '../../../components/ui/toast/useToast.js'
import { todayISO } from '../../../lib/date.js'
import { formatBRL } from '../../../lib/format.js'
import { transactionSchema } from '../schemas/transactionSchema.js'
import { mapApiError } from '../utils/formErrors.js'
import { useTransactions } from './useTransactions.js'

export function useTransactionForm({ onSaved }) {
  const { create, remove } = useTransactions()
  const { show } = useToast()
  const [formError, setFormError] = useState('')

  const { register, control, handleSubmit, setError, setFocus, formState } = useForm({
    resolver: zodResolver(transactionSchema),
    defaultValues: { type: 'IN', amount: '', description: '', date: todayISO() },
  })

  const undo = async (id) => {
    try {
      await remove(id)
      show({ message: 'Lançamento desfeito.', variant: 'neutral' })
    } catch {
      show({ message: 'Não foi possível desfazer.', variant: 'error' })
    }
  }

  const onSubmit = handleSubmit(async ({ type, amount, description, date }) => {
    setFormError('')
    let created
    try {
      created = await create({ date, description, type, amountCents: amount })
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
    let undoing = false
    show({
      message: `${type === 'IN' ? 'Entrada' : 'Saída'} de ${formatBRL(amount)} registrada.`,
      variant: 'success',
      action: {
        label: 'Desfazer',
        onClick: () => {
          if (undoing) return
          undoing = true
          undo(created.id)
        },
      },
    })
  })

  const clearFormError = () => setFormError('')
  const field = (name) => register(name, { onChange: clearFormError })
  const type = useWatch({ control, name: 'type' })

  return {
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
