import { Plus } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router'
import Alert from '../../../components/ui/Alert.jsx'
import Breadcrumb from '../../../components/ui/Breadcrumb.jsx'
import Button from '../../../components/ui/Button.jsx'
import InfoButton from '../../../components/ui/InfoButton.jsx'
import Skeleton from '../../../components/ui/Skeleton.jsx'
import { formatBRL, formatDateBR } from '../../../lib/format.js'
import CanteenFiadosList from '../components/CanteenFiadosList.jsx'
import DebtorModal from '../components/DebtorModal.jsx'
import ValuesSplit from '../components/ValuesSplit.jsx'
import { useCanteen } from '../hooks/useCanteenData.js'
import { useCanteenDialogs, useCurrentCanteen } from '../hooks/useCanteenDialogs.js'
import { useFocusAfterRecovery } from '../hooks/useFocusAfterRecovery.js'
import { isNotFoundError } from '../utils/canteenForm.js'
import { CANTEEN_PATH } from '../utils/canteenRoutes.js'
import { VALUES_HELP } from '../utils/helpTexts.js'

const BREADCRUMB = [
  { label: 'Dashboard', to: '/' },
  { label: 'Cantina', to: CANTEEN_PATH },
]

function NotFound() {
  return (
    <div className="flex flex-col gap-4">
      <Breadcrumb items={BREADCRUMB}>
        <h1 className="m-0 text-2xl leading-[30px] font-bold">Cantina não encontrada</h1>
      </Breadcrumb>
      <section className="flex flex-col items-center gap-3 rounded-panel bg-card p-8 text-center">
        <p className="m-0 text-sm text-ink-muted">
          Essa cantina não existe ou o endereço está errado.
        </p>
        <Button as={Link} to={CANTEEN_PATH} size="sm" className="no-underline max-desktop:h-11">
          Voltar para a Cantina
        </Button>
      </section>
    </div>
  )
}

function TotalCard({ canteen }) {
  return (
    <section aria-labelledby="canteen-total" className="flex flex-col gap-3 rounded-panel bg-card p-4 desktop:p-5">
      <div className="flex min-w-0 flex-col">
        <div className="flex items-center gap-1">
          <h2 id="canteen-total" className="m-0 text-[13px] font-medium text-ink-muted">
            Total da cantina
            {canteen ? ` · ${formatDateBR(canteen.date)}` : ''}
          </h2>
          <InfoButton {...VALUES_HELP} />
        </div>
        <span className="text-[clamp(26px,8vw,34px)] leading-[1.2] font-semibold tracking-tight whitespace-nowrap tabular-nums">
          {canteen ? formatBRL(canteen.totalCents) : <Skeleton className="w-40" />}
        </span>
      </div>
      <ValuesSplit
        items={[
          { label: 'Recebido', cents: canteen?.receivedCents },
          { label: 'Fiados', cents: canteen?.openFiadosCents, tone: 'owed' },
        ]}
      />
    </section>
  )
}

function FiadosPlaceholder() {
  return (
    <ul className="m-0 flex list-none flex-col gap-2 p-0">
      {[0, 1].map((index) => (
        <li key={index} className="flex items-center gap-3 rounded-field bg-frame p-3">
          <Skeleton inline={false} className="size-9 shrink-0 rounded-full" />
          <span className="flex min-w-0 flex-1 flex-col gap-1">
            <Skeleton className="w-32" />
            <Skeleton className="w-24" />
          </span>
          <Skeleton className="w-16" />
        </li>
      ))}
    </ul>
  )
}

function CanteenDetail({ id }) {
  const { data, error, loading, retrying, retry } = useCanteen(id)
  const { openAddFiado } = useCanteenDialogs()
  const [debtor, setDebtor] = useState(null)

  useCurrentCanteen(data)
  useFocusAfterRecovery(error)

  if (error && isNotFoundError(error)) return <NotFound />

  return (
    <div className="flex flex-col gap-4">
      <div className="flex flex-col gap-3 desktop:flex-row desktop:items-center desktop:justify-between">
        <Breadcrumb items={BREADCRUMB}>
          <h1 className="m-0 min-w-0 text-2xl leading-[30px] font-bold break-words">
            {data?.name ?? (error ? 'Cantina' : <Skeleton className="w-48" />)}
          </h1>
        </Breadcrumb>
        {data && (
          <Button size="sm" onClick={() => openAddFiado(data)} className="max-desktop:h-11">
            <Plus size={16} aria-hidden="true" />
            Adicionar fiado
          </Button>
        )}
      </div>
      {error && (
        <Alert
          action={
            <Button variant="secondary" size="sm" loading={retrying} keepFocusWhileLoading onClick={retry}>
              Tentar novamente
            </Button>
          }
        >
          Não foi possível carregar a cantina.
        </Alert>
      )}
      <div aria-busy={loading || retrying || undefined} className="flex flex-col gap-4">
        <TotalCard canteen={data} />
        <section aria-labelledby="canteen-fiados" className="flex flex-col gap-3 rounded-panel bg-card p-4">
          <h2 id="canteen-fiados" className="m-0 text-base leading-[22px] font-medium">
            Fiados desta cantina{data ? ` (${data.fiados.length})` : ''}
          </h2>
          {data ? (
            <CanteenFiadosList
              fiados={data.fiados}
              onSelect={(fiado) => setDebtor({ id: fiado.debtorId, name: fiado.debtorName })}
            />
          ) : (
            <FiadosPlaceholder />
          )}
        </section>
      </div>
      {debtor && <DebtorModal key={debtor.id} debtor={debtor} onClose={() => setDebtor(null)} />}
    </div>
  )
}

export default function CanteenDetailPage() {
  const { id } = useParams()
  const { state } = useLocation()
  const focusMain = Boolean(state?.focusMain)

  useEffect(() => {
    if (focusMain) document.querySelector('main')?.focus()
  }, [focusMain, id])

  return <CanteenDetail key={id} id={id} />
}
