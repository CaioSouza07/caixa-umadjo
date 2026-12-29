import { Paperclip } from 'lucide-react'
import { useEffect, useRef } from 'react'
import Skeleton from '../../../components/ui/Skeleton.jsx'
import { formatDateBR, formatSignedBRL } from '../../../lib/format.js'
import { signedAmount } from '../utils/summary.js'
import TransactionIcon from './TransactionIcon.jsx'

const ROW_CLASS = 'flex items-center gap-2.5 rounded-field bg-frame p-2.5'
const LIST_CLASS = 'm-0 flex list-none flex-col gap-2 p-0'

export function TransactionListPlaceholder({ count }) {
  return (
    <ul className={LIST_CLASS}>
      {Array.from({ length: count }, (_, index) => (
        <li key={index} className={ROW_CLASS}>
          <Skeleton inline={false} className="size-8.5 shrink-0 rounded-full" />
          <div className="flex min-w-0 flex-1 flex-col">
            <span className="text-[13px] font-medium">
              <Skeleton className="w-36" />
            </span>
            <span className="text-[11px]">
              <Skeleton className="w-16" />
            </span>
          </div>
          <span className="text-[13px] font-semibold">
            <Skeleton className="w-16" />
          </span>
        </li>
      ))}
    </ul>
  )
}

function ReceiptMark({ receipt }) {
  if (!receipt) return null
  return (
    <>
      <Paperclip size={12} aria-hidden="true" />
      {receipt.archivedIn ? (
        <span className="rounded-full bg-chip px-1.5 font-medium">Comprovante arquivado</span>
      ) : (
        <span className="sr-only">Com comprovante</span>
      )}
    </>
  )
}

function rowButtons(list) {
  return [...list.querySelectorAll('button')]
}

export default function TransactionList({ transactions, onSelect }) {
  const listRef = useRef(null)
  const lastFocus = useRef(null)

  useEffect(() => {
    const last = lastFocus.current
    if (!last || last.element.isConnected) return
    lastFocus.current = null
    const active = document.activeElement
    if (active && active !== document.body) return
    const buttons = rowButtons(listRef.current)
    const target = buttons[Math.min(last.index, buttons.length - 1)] ?? document.querySelector('main')
    target?.focus()
  }, [transactions])

  useEffect(
    () => () => {
      const last = lastFocus.current
      if (!last || last.element.isConnected) return
      const active = document.activeElement
      if (!active || active === document.body) document.querySelector('main')?.focus()
    },
    [],
  )

  const rememberFocus = (event) => {
    const index = rowButtons(listRef.current).indexOf(event.target)
    if (index >= 0) lastFocus.current = { element: event.target, index }
  }

  const forgetFocus = (event) => {
    const next = event.relatedTarget
    if (next && !listRef.current.contains(next) && !next.closest('[role="dialog"]')) {
      lastFocus.current = null
    }
  }

  return (
    <ul ref={listRef} onFocus={rememberFocus} onBlur={forgetFocus} className={LIST_CLASS}>
      {transactions.map((transaction) => {
        const amount = signedAmount(transaction)
        return (
          <li key={transaction.id}>
            <button
              type="button"
              aria-haspopup="dialog"
              onClick={() => onSelect(transaction)}
              className={`${ROW_CLASS} w-full border-0 text-left text-ink transition-colors hover:bg-chip`}
            >
              <TransactionIcon type={transaction.type} />
              <span className="flex min-w-0 flex-1 flex-col">
                <span className="truncate text-[13px] font-medium">{transaction.description}</span>
                <span className="flex flex-wrap items-center gap-x-1.5 gap-y-0.5 text-[11px] text-ink-muted">
                  {formatDateBR(transaction.date)}
                  <ReceiptMark receipt={transaction.receipt} />
                </span>
              </span>
              <span
                className={`text-[13px] font-semibold whitespace-nowrap tabular-nums ${
                  amount < 0 ? 'text-danger' : 'text-success'
                }`}
              >
                {formatSignedBRL(amount)}
              </span>
            </button>
          </li>
        )
      })}
    </ul>
  )
}
