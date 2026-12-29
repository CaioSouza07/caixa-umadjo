import { useState } from 'react'
import { useToast } from '../../../components/ui/toast/useToast.js'
import { ApiError } from '../../../lib/http.js'
import { UNEXPECTED_ERROR } from '../utils/formErrors.js'
import { singleUseAction, toTransactionData } from '../utils/transaction.js'
import { useTransactions } from './useTransactions.js'

export function useTransactionDelete({ transaction, onDeleted }) {
  const { create, remove } = useTransactions()
  const { show } = useToast()
  const [confirming, setConfirming] = useState(false)
  const [deleting, setDeleting] = useState(false)
  const [error, setError] = useState('')

  const restore = async () => {
    try {
      await create(toTransactionData(transaction))
      show({
        message: transaction.receipt
          ? 'Lançamento restaurado, sem o comprovante.'
          : 'Lançamento restaurado.',
        variant: 'neutral',
      })
    } catch {
      show({ message: 'Não foi possível desfazer.', variant: 'error' })
    }
  }

  const requestDelete = async () => {
    if (deleting) return
    if (!confirming) {
      setError('')
      setConfirming(true)
      return
    }

    setDeleting(true)
    setError('')
    try {
      await remove(transaction.id)
    } catch (failure) {
      setDeleting(false)
      setConfirming(false)
      setError(failure instanceof ApiError ? failure.message : UNEXPECTED_ERROR)
      return
    }

    onDeleted()
    show({
      message: 'Lançamento excluído.',
      variant: 'neutral',
      action: singleUseAction('Desfazer', restore),
    })
  }

  return { confirming, deleting, error, requestDelete }
}
