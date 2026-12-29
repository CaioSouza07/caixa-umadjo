import { zodResolver } from '@hookform/resolvers/zod'
import { useEffect, useRef, useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import { useToast } from '../../../components/ui/toast/useToast.js'
import { todayISO } from '../../../lib/date.js'
import { formatBRL, formatDecimalBR } from '../../../lib/format.js'
import { transactionSchema } from '../schemas/transactionSchema.js'
import { mapApiError } from '../utils/formErrors.js'
import { receiptChange, receiptErrorMessage, RECEIPT_UPLOAD_FAILED } from '../utils/receipt.js'
import { sameTransactionData, singleUseAction, toTransactionData } from '../utils/transaction.js'
import { useReceiptPicker } from './useReceiptPicker.js'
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

function initialReceipt(transaction) {
  return transaction?.receipt ? { kind: 'current', fileName: transaction.receipt.fileName } : null
}

export function useTransactionForm({ transaction, onSaved }) {
  const { create, update, remove, attachReceipt, removeReceipt } = useTransactions()
  const { show } = useToast()
  const [formError, setFormError] = useState('')
  const [receipt, setReceipt] = useState(() => initialReceipt(transaction))
  const [uploading, setUploading] = useState(false)
  const receiptRef = useRef(null)
  const saved = useRef(transaction)
  const inFlight = useRef(false)
  const focusReceipt = useRef(false)
  const editing = Boolean(transaction)

  const picker = useReceiptPicker({
    onReady: (file) => setReceipt({ kind: 'new', file, fileName: file.name }),
  })

  const { register, control, handleSubmit, setError, setFocus, formState } = useForm({
    resolver: zodResolver(transactionSchema),
    defaultValues: defaultValues(transaction),
  })

  const { isSubmitting } = formState

  useEffect(() => {
    if (isSubmitting || !focusReceipt.current) return
    focusReceipt.current = false
    receiptRef.current?.focus()
  }, [isSubmitting])

  const undo = async (action, message) => {
    try {
      await action()
      show({ message, variant: 'neutral' })
    } catch {
      show({ message: 'Não foi possível desfazer.', variant: 'error' })
    }
  }

  const notifyCreated = (created, data) => {
    show({
      message: `${data.type === 'IN' ? 'Entrada' : 'Saída'} de ${formatBRL(data.amountCents)} registrada.`,
      variant: 'success',
      action: singleUseAction('Desfazer', () =>
        undo(() => remove(created.id), 'Lançamento desfeito.'),
      ),
    })
  }

  const notifyUpdated = (data, change) => {
    if (!sameTransactionData(transaction, data) || !change) {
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
      message: change === 'remove' ? 'Comprovante removido.' : 'Comprovante atualizado.',
      variant: 'success',
    })
  }

  const showFieldErrors = (error) => {
    const { fieldErrors, formError: message } = mapApiError(error)
    fieldErrors.forEach(({ field, message: fieldMessage }) =>
      setError(field, { message: fieldMessage }),
    )
    setFormError(message)
    if (fieldErrors.length > 0) setFocus(fieldErrors[0].field)
  }

  const showReceiptError = (message) => {
    picker.setError(message)
    focusReceipt.current = true
  }

  const submitCreate = async (data) => {
    let created
    try {
      created = await create(data)
    } catch (error) {
      showFieldErrors(error)
      return
    }

    if (receipt?.kind === 'new') {
      setUploading(true)
      try {
        await attachReceipt(created.id, receipt.file)
      } catch {
        onSaved()
        show({ message: RECEIPT_UPLOAD_FAILED, variant: 'error' })
        return
      }
    }

    onSaved()
    notifyCreated(created, data)
  }

  const submitEdit = async (data) => {
    const change = receiptChange(saved.current.receipt, receipt)

    if (!change || !sameTransactionData(saved.current, data)) {
      try {
        saved.current = await update(transaction.id, data)
      } catch (error) {
        showFieldErrors(error)
        return
      }
    }

    if (change === 'upload') {
      setUploading(true)
      try {
        saved.current = await attachReceipt(transaction.id, receipt.file)
      } catch (error) {
        setUploading(false)
        showReceiptError(receiptErrorMessage(error))
        return
      }
    } else if (change === 'remove') {
      try {
        await removeReceipt(transaction.id)
        saved.current = { ...saved.current, receipt: null }
      } catch (error) {
        showReceiptError(receiptErrorMessage(error))
        return
      }
    }

    onSaved()
    notifyUpdated(data, change)
  }

  const submit = async ({ type, amount, description, date }) => {
    if (inFlight.current || picker.preparing) return
    inFlight.current = true
    setFormError('')
    picker.setError('')
    const data = { date, description, type, amountCents: amount }
    try {
      await (editing ? submitEdit(data) : submitCreate(data))
    } finally {
      inFlight.current = false
    }
  }

  const onSubmit = (event) => {
    if (inFlight.current) {
      event?.preventDefault()
      return undefined
    }
    return handleSubmit(submit)(event)
  }

  const clearFormError = () => setFormError('')
  const field = (name) => register(name, { onChange: clearFormError })
  const type = useWatch({ control, name: 'type' })

  const selectReceipt = (file) => {
    clearFormError()
    picker.pick(file)
  }

  const clearReceipt = () => {
    clearFormError()
    picker.cancel()
    setReceipt(null)
  }

  return {
    editing,
    field,
    control,
    type,
    today: todayISO(),
    errors: formState.errors,
    formError,
    clearFormError,
    submitting: isSubmitting,
    uploading,
    onSubmit,
    receiptField: {
      ref: receiptRef,
      fileName: receipt?.fileName ?? null,
      replaceable: receipt?.kind === 'current',
      preparing: picker.preparing,
      error: picker.error,
      onSelect: selectReceipt,
      onRemove: clearReceipt,
    },
  }
}
