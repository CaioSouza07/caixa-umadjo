import { ChevronRight } from 'lucide-react'
import { Link } from 'react-router'
import Alert from '../../../components/ui/Alert.jsx'
import Button from '../../../components/ui/Button.jsx'
import Skeleton from '../../../components/ui/Skeleton.jsx'
import Tag from '../../../components/ui/Tag.jsx'
import { formatBRL } from '../../../lib/format.js'
import { canteenLine, canteenTag } from '../utils/canteen.js'
import { canteenPath } from '../utils/canteenRoutes.js'
import CanteenIcon from './CanteenIcon.jsx'
import ValuesSplit from './ValuesSplit.jsx'

const SELECT_CLASS =
  'box-border h-10 min-w-0 rounded-full border border-line bg-card px-3 text-sm font-semibold text-ink max-desktop:h-11'

const ROW_CLASS = 'flex items-center gap-3 rounded-field bg-frame p-3'

function SummaryCard({ year, years, onYearChange, summary }) {
  return (
    <section
      aria-labelledby="canteens-summary"
      className="flex flex-col gap-3 rounded-panel bg-card p-4 desktop:p-5"
    >
      <div className="flex items-start justify-between gap-3">
        <div className="flex min-w-0 flex-col">
          <h2 id="canteens-summary" className="m-0 text-[13px] font-medium text-ink-muted">
            Total das cantinas em {year}
          </h2>
          <span className="text-[clamp(26px,8vw,34px)] leading-[1.2] font-semibold tracking-tight whitespace-nowrap tabular-nums">
            {summary ? formatBRL(summary.totalCents) : <Skeleton className="w-40" />}
          </span>
        </div>
        <select
          aria-label="Ano"
          value={year}
          onChange={(event) => onYearChange(Number(event.target.value))}
          className={SELECT_CLASS}
        >
          {years.map((option) => (
            <option key={option} value={option}>
              {option}
            </option>
          ))}
        </select>
      </div>
      <ValuesSplit
        items={[
          { label: 'Recebido', cents: summary?.receivedCents },
          { label: 'Fiados', cents: summary?.openFiadosCents, tone: 'owed' },
        ]}
      />
    </section>
  )
}

function CanteenListPlaceholder() {
  return (
    <ul className="m-0 flex list-none flex-col gap-2 p-0">
      {[0, 1, 2].map((index) => (
        <li key={index} className={ROW_CLASS}>
          <Skeleton inline={false} className="size-9 shrink-0 rounded-full" />
          <span className="flex min-w-0 flex-1 flex-col gap-1">
            <Skeleton className="w-36" />
            <Skeleton className="w-52" />
          </span>
          <Skeleton className="w-16" />
        </li>
      ))}
    </ul>
  )
}

function CanteenList({ items }) {
  return (
    <ul className="m-0 flex list-none flex-col gap-2 p-0">
      {items.map((item) => {
        const tag = canteenTag(item)
        return (
          <li key={item.id}>
            <Link
              to={canteenPath(item.id)}
              className={`${ROW_CLASS} text-ink no-underline transition-colors hover:bg-chip`}
            >
              <CanteenIcon />
              <span className="flex min-w-0 flex-1 flex-col gap-0.5">
                <span className="truncate text-sm font-semibold">{item.name}</span>
                <span className="text-xs text-ink-muted tabular-nums">{canteenLine(item)}</span>
                <span className="mt-0.5 desktop:hidden">
                  <Tag tone={tag.tone}>{tag.label}</Tag>
                </span>
              </span>
              <span className="max-desktop:hidden">
                <Tag tone={tag.tone}>{tag.label}</Tag>
              </span>
              <span className="text-sm font-semibold whitespace-nowrap tabular-nums">
                {formatBRL(item.totalCents)}
              </span>
              <ChevronRight size={18} className="shrink-0 text-ink-muted" aria-hidden="true" />
            </Link>
          </li>
        )
      })}
    </ul>
  )
}

export default function CanteensTab({ year, years, onYearChange, canteens }) {
  const { data, error, loading, retrying, retry } = canteens

  let list
  if (data == null) list = <CanteenListPlaceholder />
  else if (data.items.length === 0) {
    list = <p className="m-0 py-6 text-center text-[13px] text-ink-muted">Nenhuma cantina em {year}.</p>
  } else list = <CanteenList items={data.items} />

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
          Não foi possível carregar as cantinas.
        </Alert>
      )}
      <div aria-busy={loading || retrying || undefined} className="flex flex-col gap-4">
        <SummaryCard year={year} years={years} onYearChange={onYearChange} summary={data?.summary} />
        <section aria-labelledby="canteens-list" className="flex flex-col gap-3 rounded-panel bg-card p-4">
          <h2 id="canteens-list" className="m-0 text-base leading-[22px] font-medium">
            Cantinas de {year}
          </h2>
          {list}
        </section>
      </div>
    </div>
  )
}
