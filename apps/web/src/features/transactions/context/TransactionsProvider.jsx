import { useCallback, useMemo, useState } from 'react'
import { createTransaction, deleteTransaction, updateTransaction } from '../api/transactionsApi.js'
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

  const value = useMemo(
    () => ({ version, create, update, remove }),
    [version, create, update, remove],
  )

  return <TransactionsContext value={value}>{children}</TransactionsContext>
}
