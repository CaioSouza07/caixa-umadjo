import { useContext } from 'react'
import { TransactionFormContext } from '../context/TransactionFormContext.js'

export function useTransactionFormModal() {
  const context = useContext(TransactionFormContext)
  if (!context) {
    throw new Error('useTransactionFormModal deve ser usado dentro de TransactionFormProvider')
  }
  return context
}
