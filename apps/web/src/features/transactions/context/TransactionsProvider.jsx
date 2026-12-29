import { useCallback, useMemo, useState } from 'react'
import {
  createTransaction,
  deleteReceipt,
  deleteTransaction,
  updateTransaction,
  uploadReceipt,
} from '../api/transactionsApi.js'
import { isReceiptAlreadyRemoved } from '../utils/receipt.js'
import { TransactionsContext } from './TransactionsContext.js'

export default function TransactionsProvider({ children }) {
  const [version, setVersion] = useState(0)

  const bump = useCallback(() => setVersion((current) => current + 1), [])

  const create = useCallback(
    async (data) => {
      const created = await createTransaction(data)
      bump()
      return created
    },
    [bump],
  )

  const update = useCallback(
    async (id, data) => {
      const updated = await updateTransaction(id, data)
      bump()
      return updated
    },
    [bump],
  )

  const remove = useCallback(
    async (id) => {
      await deleteTransaction(id)
      bump()
    },
    [bump],
  )

  const attachReceipt = useCallback(
    async (id, file) => {
      const updated = await uploadReceipt(id, file)
      bump()
      return updated
    },
    [bump],
  )

  const removeReceipt = useCallback(
    async (id) => {
      try {
        await deleteReceipt(id)
      } catch (error) {
        if (!isReceiptAlreadyRemoved(error)) throw error
      }
      bump()
    },
    [bump],
  )

  const value = useMemo(
    () => ({ version, refresh: bump, create, update, remove, attachReceipt, removeReceipt }),
    [version, bump, create, update, remove, attachReceipt, removeReceipt],
  )

  return <TransactionsContext value={value}>{children}</TransactionsContext>
}
