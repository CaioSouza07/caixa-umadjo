import { useRef, useState } from 'react'
import { receiptErrorMessage } from '../utils/receipt.js'
import { useReceiptPicker } from './useReceiptPicker.js'
import { useTransactions } from './useTransactions.js'

export function useReceiptAttach({ transaction, onAttached }) {
  const { attachReceipt } = useTransactions()
  const [attaching, setAttaching] = useState(false)
  const inFlight = useRef(false)

  const upload = async (file) => {
    if (inFlight.current) return
    inFlight.current = true
    setAttaching(true)
    try {
      const updated = await attachReceipt(transaction.id, file)
      onAttached(updated)
    } catch (error) {
      picker.setError(receiptErrorMessage(error))
    } finally {
      inFlight.current = false
      setAttaching(false)
    }
  }

  const picker = useReceiptPicker({ onReady: upload })

  return {
    attaching,
    preparing: picker.preparing,
    busy: attaching || picker.preparing,
    error: picker.error,
    select: (file) => {
      if (inFlight.current) return
      picker.pick(file)
    },
  }
}
