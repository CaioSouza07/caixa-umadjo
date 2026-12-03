import { useCallback, useMemo, useRef, useState } from 'react'
import { createMockTransactions, INITIAL_BALANCE_CENTS } from '../mocks/transactions.js'
import { TransactionsContext } from './TransactionsContext.js'

export default function TransactionsProvider({ children }) {
  const [transactions, setTransactions] = useState(createMockTransactions)
  const sequence = useRef(0)

  const addTransaction = useCallback((data) => {
    sequence.current += 1
    const id = `local-${sequence.current}`
    setTransactions((current) => [...current, { ...data, id }])
    return id
  }, [])

  const removeTransaction = useCallback((id) => {
    setTransactions((current) => current.filter((transaction) => transaction.id !== id))
  }, [])

  const value = useMemo(
    () => ({
      transactions,
      initialBalanceCents: INITIAL_BALANCE_CENTS,
      addTransaction,
      removeTransaction,
    }),
    [transactions, addTransaction, removeTransaction],
  )

  return <TransactionsContext value={value}>{children}</TransactionsContext>
}
