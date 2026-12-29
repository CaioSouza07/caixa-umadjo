import { useState } from 'react'
import Alert from '../../../components/ui/Alert.jsx'
import Button from '../../../components/ui/Button.jsx'
import InfoButton from '../../../components/ui/InfoButton.jsx'
import Modal from '../../../components/ui/Modal.jsx'
import Skeleton from '../../../components/ui/Skeleton.jsx'
import Tag from '../../../components/ui/Tag.jsx'
import { useToast } from '../../../components/ui/toast/useToast.js'
import { formatBRL } from '../../../lib/format.js'
import { useCanteenActions } from '../hooks/useCanteenActions.js'
import { useDebtor } from '../hooks/useCanteenData.js'
import { useConfirmAction } from '../hooks/useConfirmAction.js'
import { useRowFocusRestore } from '../hooks/useRowFocusRestore.js'
import {
  canteenEventLine,
  forgivenMessage,
  openFiadosLine,
  openFiadosTotals,
  receivedMessage,
} from '../utils/canteen.js'
import { apiErrorMessage, isNotFoundError, isStaleFiadoError } from '../utils/canteenForm.js'
import { RESOLVE_HELP } from '../utils/helpTexts.js'

const RECEIVE_ALL = 'receive-all'
const FORGIVE_ALL = 'forgive-all'

const receiveKey = (fiado) => `receive:${fiado.id}`
const forgiveKey = (fiado) => `forgive:${fiado.id}`

const dialogOf = (list) => list?.closest('[role="dialog"]')

function confirmText(key, { name, fiados, totalCents }) {
  if (!key) return ''
  if (key === RECEIVE_ALL) {
    return `Ative "Confirmar ${formatBRL(totalCents)}" para receber tudo de ${name}.`
  }
  if (key === FORGIVE_ALL) {
    return `Ative "Confirmar perdão" para perdoar todos os fiados de ${name}.`
  }
  const fiado = fiados.find((item) => key === receiveKey(item) || key === forgiveKey(item))
  if (!fiado) return ''
  return key === receiveKey(fiado)
    ? `Ative "Confirmar" para registrar que ${name} pagou ${formatBRL(fiado.amountCents)}.`
    : `Ative "Confirmar perdão" para perdoar o fiado de ${formatBRL(fiado.amountCents)}.`
}

function buttonState(confirm, key, labels) {
  if (confirm.busy === key) return { label: labels.busy, confirming: true, loading: true }
  if (confirm.confirming === key) return { label: labels.confirm, confirming: true, loading: false }
  return { label: labels.idle, confirming: false, loading: false }
}

function ActionButton({ confirm, actionKey, labels, tone, context, onRequest, ...props }) {
  const { label, confirming, loading } = buttonState(confirm, actionKey, labels)
  const idleVariant = tone === 'danger' ? 'dangerOutline' : 'primary'
  const confirmVariant = tone === 'danger' ? 'danger' : 'success'

  return (
    <Button
      variant={confirming ? confirmVariant : idleVariant}
      loading={loading}
      keepFocusWhileLoading
      disabled={confirm.busy != null && confirm.busy !== actionKey}
      onClick={onRequest}
      {...props}
    >
      {label}
      {context && <span className="sr-only"> — {context}</span>}
    </Button>
  )
}

function FiadoCardPlaceholder() {
  return (
    <li className="flex flex-col gap-3 rounded-field bg-frame p-3">
      <div className="flex justify-between gap-3">
        <span className="flex flex-col gap-1.5">
          <Skeleton className="w-40" />
          <Skeleton className="w-24" />
        </span>
        <Skeleton className="w-16" />
      </div>
      <Skeleton inline={false} className="h-10 w-full rounded-full" />
    </li>
  )
}

export default function DebtorModal({ debtor, onClose }) {
  const { data, error: loadError, loading, retrying, retry } = useDebtor(debtor.id)
  const actions = useCanteenActions()
  const { show } = useToast()
  const confirm = useConfirmAction()
  const [hidden, setHidden] = useState(() => new Set())
  const [error, setError] = useState('')

  const name = data?.name ?? debtor.name
  const fiados = data ? data.openFiados.filter((fiado) => !hidden.has(fiado.id)) : null
  const totals = openFiadosTotals(fiados ?? [])
  const { listRef, onFocus, onBlur } = useRowFocusRestore(fiados, dialogOf)

  const hide = (ids) => setHidden((current) => new Set([...current, ...ids]))

  const fail = (failure) => {
    setError(apiErrorMessage(failure))
    if (isStaleFiadoError(failure)) actions.refresh()
  }

  const run = (key, action) => {
    setError('')
    confirm.request(key, async () => {
      try {
        await action()
      } catch (failure) {
        fail(failure)
      }
    })
  }

  const receiveOne = (fiado) =>
    run(receiveKey(fiado), async () => {
      const result = await actions.receiveFiado(fiado.id)
      const last = fiados.length === 1
      hide([fiado.id])
      if (last) onClose()
      show({ message: receivedMessage(result.amountCents, name), variant: 'success' })
    })

  const forgiveOne = (fiado) =>
    run(forgiveKey(fiado), async () => {
      const result = await actions.forgiveFiado(fiado.id)
      const last = fiados.length === 1
      hide([fiado.id])
      if (last) onClose()
      show({ message: forgivenMessage(result.amountCents, name), variant: 'neutral' })
    })

  const receiveEverything = () =>
    run(RECEIVE_ALL, async () => {
      const result = await actions.receiveAll(debtor.id)
      onClose()
      show({ message: receivedMessage(result.amountCents, name), variant: 'success' })
    })

  const forgiveEverything = () =>
    run(FORGIVE_ALL, async () => {
      const result = await actions.forgiveAll(debtor.id)
      onClose()
      show({ message: forgivenMessage(result.amountCents, name), variant: 'neutral' })
    })

  const hasFiados = fiados != null && fiados.length > 0

  let content
  if (loadError) {
    content = isNotFoundError(loadError) ? (
      <Alert>{apiErrorMessage(loadError)}</Alert>
    ) : (
      <Alert
        action={
          <Button variant="secondary" size="sm" loading={retrying} keepFocusWhileLoading onClick={retry}>
            Tentar novamente
          </Button>
        }
      >
        Não foi possível carregar os fiados.
      </Alert>
    )
  } else if (loading) {
    content = (
      <ul aria-busy="true" className="m-0 flex list-none flex-col gap-2 p-0">
        <FiadoCardPlaceholder />
        <FiadoCardPlaceholder />
      </ul>
    )
  }

  return (
    <Modal
      title={name}
      subtitle={hasFiados ? openFiadosLine(totals) : undefined}
      titleAction={<InfoButton {...RESOLVE_HELP} />}
      onClose={onClose}
      dismissible={confirm.busy == null}
      footer={
        hasFiados && (
          <div className="flex flex-col gap-2 desktop:flex-row desktop:justify-end">
            <ActionButton
              confirm={confirm}
              actionKey={FORGIVE_ALL}
              tone="danger"
              size="lg"
              labels={{ idle: 'Perdoar tudo', confirm: 'Confirmar perdão', busy: 'Perdoando…' }}
              context={`todos os fiados de ${name}`}
              onRequest={forgiveEverything}
            />
            <ActionButton
              confirm={confirm}
              actionKey={RECEIVE_ALL}
              size="lg"
              labels={{
                idle: `Receber tudo · ${formatBRL(totals.totalCents)}`,
                confirm: `Confirmar ${formatBRL(totals.totalCents)}`,
                busy: 'Recebendo…',
              }}
              onRequest={receiveEverything}
            />
          </div>
        )
      }
    >
      <Alert>{error}</Alert>
      {content}
      {fiados && hasFiados && (
        <div className="flex flex-wrap items-center justify-between gap-x-3 gap-y-1 rounded-field bg-owed-soft px-4 py-3 text-owed">
          <span className="text-[13px]">Total em aberto</span>
          <span className="text-2xl leading-8 font-semibold whitespace-nowrap tabular-nums">
            {formatBRL(totals.totalCents)}
          </span>
        </div>
      )}
      {fiados && !hasFiados && (
        <p className="m-0 rounded-field bg-frame px-4 py-3 text-[13px] text-ink-muted">
          Nenhum fiado em aberto.
        </p>
      )}
      <ul
        ref={listRef}
        onFocus={onFocus}
        onBlur={onBlur}
        className="m-0 flex list-none flex-col gap-2 p-0 empty:hidden"
      >
        {(fiados ?? []).map((fiado) => {
          const context = `${canteenEventLine(fiado.canteenName, fiado.canteenDate)}, ${formatBRL(fiado.amountCents)}`
          return (
            <li key={fiado.id} data-row className="flex flex-col gap-3 rounded-field bg-frame p-3">
              <div className="flex items-start justify-between gap-3">
                <span className="flex min-w-0 flex-col">
                  <span className="text-[13px] font-semibold break-words">
                    {canteenEventLine(fiado.canteenName, fiado.canteenDate)}
                  </span>
                  <span className="text-xs text-ink-muted break-words">{fiado.description}</span>
                </span>
                <span className="flex shrink-0 flex-col items-end gap-1">
                  <span className="text-[15px] font-semibold whitespace-nowrap tabular-nums">
                    {formatBRL(fiado.amountCents)}
                  </span>
                  <Tag tone="owed">Em aberto</Tag>
                </span>
              </div>
              <div className="grid grid-cols-2 gap-2">
                <ActionButton
                  confirm={confirm}
                  actionKey={forgiveKey(fiado)}
                  tone="danger"
                  size="sm"
                  labels={{ idle: 'Perdoar', confirm: 'Confirmar perdão', busy: 'Perdoando…' }}
                  context={context}
                  onRequest={() => forgiveOne(fiado)}
                  className="max-desktop:h-11"
                />
                <ActionButton
                  confirm={confirm}
                  actionKey={receiveKey(fiado)}
                  size="sm"
                  labels={{ idle: 'Recebi', confirm: 'Confirmar', busy: 'Recebendo…' }}
                  context={context}
                  onRequest={() => receiveOne(fiado)}
                  className="max-desktop:h-11"
                />
              </div>
            </li>
          )
        })}
      </ul>
      <p aria-live="polite" className="sr-only">
        {confirmText(confirm.confirming, { name, fiados: fiados ?? [], totalCents: totals.totalCents })}
      </p>
    </Modal>
  )
}
