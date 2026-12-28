import { useContext } from 'react'
import { TransactionDetailsContext } from '../context/TransactionDetailsContext.js'

export function useTransactionDetails() {
  const context = useContext(TransactionDetailsContext)
  if (!context) {
    throw new Error('useTransactionDetails deve ser usado dentro de TransactionDetailsProvider')
  }
  return context
}
