import { useCallback, useMemo, useState } from 'react'
import NewTransactionModal from '../components/NewTransactionModal.jsx'
import { NewTransactionContext } from './NewTransactionContext.js'

export default function NewTransactionProvider({ children }) {
  const [open, setOpen] = useState(false)

  const openNewTransaction = useCallback(() => setOpen(true), [])
  const close = useCallback(() => setOpen(false), [])

  const value = useMemo(() => ({ openNewTransaction }), [openNewTransaction])

  return (
    <NewTransactionContext value={value}>
      {children}
      {open && <NewTransactionModal onClose={close} />}
    </NewTransactionContext>
  )
}
