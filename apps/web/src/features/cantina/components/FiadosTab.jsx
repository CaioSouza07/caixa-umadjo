import Alert from '../../../components/ui/Alert.jsx'
import Avatar from '../../../components/ui/Avatar.jsx'
import Button from '../../../components/ui/Button.jsx'
import Skeleton from '../../../components/ui/Skeleton.jsx'
import { formatBRL, initials } from '../../../lib/format.js'
import { useRowFocusRestore } from '../hooks/useRowFocusRestore.js'
import { debtorLine, peopleText } from '../utils/canteen.js'

const ROW_CLASS = 'flex w-full items-center gap-3 rounded-field bg-frame p-3'

function DebtorListPlaceholder() {
  return (
    <ul className="m-0 flex list-none flex-col gap-2 p-0">
      {[0, 1, 2].map((index) => (
        <li key={index} className={ROW_CLASS}>
          <Skeleton inline={false} className="size-9 shrink-0 rounded-full" />
          <span className="flex min-w-0 flex-1 flex-col gap-1">
            <Skeleton className="w-32" />
            <Skeleton className="w-40" />
          </span>
          <Skeleton className="w-16" />
        </li>
      ))}
    </ul>
  )
}

function DebtorList({ items, onSelect }) {
  const { listRef, onFocus, onBlur } = useRowFocusRestore(items)

  return (
    <ul ref={listRef} onFocus={onFocus} onBlur={onBlur} className="m-0 flex list-none flex-col gap-2 p-0">
      {items.map((debtor) => (
        <li key={debtor.id}>
          <button
            type="button"
            data-row
            aria-haspopup="dialog"
            onClick={() => onSelect(debtor)}
            className={`${ROW_CLASS} border-0 text-left text-ink transition-colors hover:bg-chip`}
          >
            <Avatar initials={initials(debtor.name)} />
            <span className="flex min-w-0 flex-1 flex-col">
              <span className="truncate text-sm font-semibold">{debtor.name}</span>
              <span className="text-xs text-ink-muted">{debtorLine(debtor)}</span>
            </span>
            <span className="text-sm font-semibold whitespace-nowrap text-owed tabular-nums">
              {formatBRL(debtor.openCents)}
            </span>
          </button>
        </li>
      ))}
    </ul>
  )
}

export default function FiadosTab({ debtors, onSelect }) {
  const { data, error, loading, retrying, retry } = debtors

  let list
  if (data == null) list = <DebtorListPlaceholder />
  else if (data.items.length === 0) {
    list = (
      <p className="m-0 py-6 text-center text-[13px] text-ink-muted">
        Ninguém devendo. Os fiados são anotados dentro de cada cantina.
      </p>
    )
  } else list = <DebtorList items={data.items} onSelect={onSelect} />

  return (
    <div className="flex flex-col gap-4">
      {error && (
        <Alert
          action={
            <Button variant="secondary" size="sm" loading={retrying} keepFocusWhileLoading onClick={retry}>
              Tentar novamente
            </Button>
          }
        >
          Não foi possível carregar os fiados.
        </Alert>
      )}
      <div aria-busy={loading || retrying || undefined} className="flex flex-col gap-4">
        <section
          aria-labelledby="fiados-owed"
          className="flex flex-col gap-0.5 rounded-panel bg-owed-soft p-4 text-owed desktop:p-5"
        >
          <h2 id="fiados-owed" className="m-0 text-[13px] font-medium">
            A receber
          </h2>
          <span className="text-[clamp(26px,8vw,34px)] leading-[1.2] font-semibold tracking-tight whitespace-nowrap tabular-nums">
            {data ? formatBRL(data.summary.totalOpenCents) : <Skeleton className="w-40" />}
          </span>
          <span className="text-xs">
            {data ? peopleText(data.summary.debtorsCount) : <Skeleton className="w-24" />}
          </span>
        </section>
        <section aria-labelledby="debtors-list" className="flex flex-col gap-3 rounded-panel bg-card p-4">
          <h2 id="debtors-list" className="m-0 text-base leading-[22px] font-medium">
            Pessoas devendo
          </h2>
          {list}
        </section>
      </div>
    </div>
  )
}
