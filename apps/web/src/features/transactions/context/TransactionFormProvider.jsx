import { useCallback, useMemo, useState } from 'react'
import TransactionFormModal from '../components/TransactionFormModal.jsx'
import { TransactionFormContext } from './TransactionFormContext.js'

export default function TransactionFormProvider({ children }) {
  const [form, setForm] = useState(null)

  const openNewTransaction = useCallback(() => setForm({ transaction: null }), [])
  const openEditTransaction = useCallback((transaction) => setForm({ transaction }), [])
  const close = useCallback(() => setForm(null), [])

  const value = useMemo(
    () => ({ openNewTransaction, openEditTransaction }),
    [openNewTransaction, openEditTransaction],
  )

  return (
    <TransactionFormContext value={value}>
      {children}
      {form && <TransactionFormModal transaction={form.transaction} onClose={close} />}
    </TransactionFormContext>
  )
}
