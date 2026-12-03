import { useContext } from 'react'
import { NewTransactionContext } from '../context/NewTransactionContext.js'

export function useNewTransaction() {
  const context = useContext(NewTransactionContext)
  if (!context) throw new Error('useNewTransaction deve ser usado dentro de NewTransactionProvider')
  return context
}
