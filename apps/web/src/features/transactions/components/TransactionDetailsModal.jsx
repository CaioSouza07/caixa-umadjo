import { Pencil, Store, Trash2 } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router'
import Alert from '../../../components/ui/Alert.jsx'
import Button from '../../../components/ui/Button.jsx'
import Modal from '../../../components/ui/Modal.jsx'
import { formatDateBR, formatSignedBRL } from '../../../lib/format.js'
import { transactionCanteenLink } from '../../cantina/utils/canteenRoutes.js'
import { useReceiptAttach } from '../hooks/useReceiptAttach.js'
import { useTransactionDelete } from '../hooks/useTransactionDelete.js'
import { useTransactionFormModal } from '../hooks/useTransactionFormModal.js'
import { signedAmount } from '../utils/summary.js'
import { isEditable, TYPE_LABELS } from '../utils/transaction.js'
import TransactionIcon from './TransactionIcon.jsx'
import TransactionReceipt from './TransactionReceipt.jsx'

function headerProps(transaction) {
  return {
    title: transaction.description,
    icon: <TransactionIcon type={transaction.type} />,
    subtitle: `${TYPE_LABELS[transaction.type]} · ${formatDateBR(transaction.date)}`,
  }
}

function useCurrentTransaction(initial) {
  const [transaction, setTransaction] = useState(initial)
  const cardRef = useRef(null)
  const focusCard = useRef(false)

  useEffect(() => {
    if (!focusCard.current || !transaction.receipt) return
    focusCard.current = false
    cardRef.current?.focus()
  }, [transaction.receipt])

  const attach = useReceiptAttach({
    transaction,
    onAttached: (updated) => {
      focusCard.current = true
      setTransaction(updated)
    },
  })

  return { transaction, attach, cardRef }
}

function DetailsBody({ transaction, attach, cardRef, disabled }) {
  const amount = signedAmount(transaction)

  return (
    <>
      <div className="flex flex-wrap items-center justify-between gap-x-3 gap-y-1 rounded-field bg-frame px-4 py-3">
        <span className="text-[13px] text-ink-muted">Valor</span>
        <span
          className={`text-2xl leading-8 font-semibold whitespace-nowrap tabular-nums ${
            amount < 0 ? 'text-danger' : 'text-success'
          }`}
        >
          {formatSignedBRL(amount)}
        </span>
      </div>
      <TransactionReceipt
        receipt={transaction.receipt}
        attach={attach}
        disabled={disabled}
        cardRef={cardRef}
      />
    </>
  )
}

const RECEIPT_DELETE_WARNING = 'O comprovante também será excluído.'
const CONFIRM_INSTRUCTION = 'Ative "Confirmar exclusão" para excluir o lançamento.'

function confirmMessage(transaction) {
  return transaction.receipt ? `${RECEIPT_DELETE_WARNING} ${CONFIRM_INSTRUCTION}` : CONFIRM_INSTRUCTION
}

function deleteLabel(confirming, deleting) {
  if (deleting) return 'Excluindo…'
  return confirming ? 'Confirmar exclusão' : 'Excluir'
}

function ManualDetailsModal({ transaction: initial, onClose }) {
  const { transaction, attach, cardRef } = useCurrentTransaction(initial)
  const { openEditTransaction } = useTransactionFormModal()
  const { confirming, deleting, error, requestDelete } = useTransactionDelete({
    transaction,
    onDeleted: onClose,
  })

  const edit = () => {
    onClose()
    openEditTransaction(transaction)
  }

  return (
    <Modal
      {...headerProps(transaction)}
      onClose={onClose}
      dismissible={!deleting && !attach.attaching}
      footer={
        <div className="flex flex-col gap-2 desktop:flex-row desktop:justify-end">
          <Button
            variant={confirming || deleting ? 'danger' : 'dangerOutline'}
            size="lg"
            loading={deleting}
            keepFocusWhileLoading
            disabled={attach.busy}
            onClick={requestDelete}
          >
            {!deleting && <Trash2 size={18} aria-hidden="true" />}
            {deleteLabel(confirming, deleting)}
          </Button>
          <Button size="lg" onClick={edit} disabled={deleting || attach.attaching}>
            <Pencil size={18} aria-hidden="true" />
            Editar
          </Button>
        </div>
      }
    >
      <Alert>{error}</Alert>
      <DetailsBody
        transaction={transaction}
        attach={attach}
        cardRef={cardRef}
        disabled={deleting}
      />
      {confirming && !deleting && transaction.receipt && (
        <p
          aria-hidden="true"
          className="m-0 rounded-field bg-danger-soft px-3.5 py-3 text-[13px] font-semibold text-danger"
        >
          {RECEIPT_DELETE_WARNING}
        </p>
      )}
      <p aria-live="polite" className="sr-only">
        {confirming && !deleting ? confirmMessage(transaction) : ''}
      </p>
    </Modal>
  )
}

function CantinaDetailsModal({ transaction: initial, onClose }) {
  const { transaction, attach, cardRef } = useCurrentTransaction(initial)

  return (
    <Modal
      {...headerProps(transaction)}
      onClose={onClose}
      dismissible={!attach.attaching}
      footer={
        <div className="flex desktop:justify-end">
          <Button
            as={Link}
            to={transactionCanteenLink(transaction)}
            size="lg"
            fullWidth
            onClick={onClose}
            className="no-underline desktop:w-auto"
          >
            <Store size={18} aria-hidden="true" />
            Abrir cantina
          </Button>
        </div>
      }
    >
      <DetailsBody transaction={transaction} attach={attach} cardRef={cardRef} />
      <p className="m-0 rounded-field bg-cantina-soft px-3.5 py-3 text-[13px] text-cantina">
        Este valor veio da Cantina. Para mudar, edite pela tela Cantina.
      </p>
    </Modal>
  )
}

export default function TransactionDetailsModal({ transaction, onClose }) {
  return isEditable(transaction) ? (
    <ManualDetailsModal transaction={transaction} onClose={onClose} />
  ) : (
    <CantinaDetailsModal transaction={transaction} onClose={onClose} />
  )
}
