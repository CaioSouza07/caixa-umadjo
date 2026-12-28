import { useCallback, useMemo, useState } from 'react'
import { useLocation } from 'react-router'
import TransactionDetailsModal from '../components/TransactionDetailsModal.jsx'
import { TransactionDetailsContext } from './TransactionDetailsContext.js'

export default function TransactionDetailsProvider({ children }) {
  const { pathname } = useLocation()
  const [details, setDetails] = useState(null)

  if (details && details.pathname !== pathname) setDetails(null)

  const openTransactionDetails = useCallback(
    (transaction) => setDetails({ transaction, pathname }),
    [pathname],
  )
  const close = useCallback(() => setDetails(null), [])

  const value = useMemo(() => ({ openTransactionDetails }), [openTransactionDetails])

  return (
    <TransactionDetailsContext value={value}>
      {children}
      {details && (
        <TransactionDetailsModal
          key={details.transaction.id}
          transaction={details.transaction}
          onClose={close}
        />
      )}
    </TransactionDetailsContext>
  )
}
