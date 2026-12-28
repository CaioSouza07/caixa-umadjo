import Skeleton from '../../../components/ui/Skeleton.jsx'
import { formatBRL, formatBRLCompact } from '../../../lib/format.js'
import { barHeightPercent } from '../../transactions/utils/summary.js'
import Panel from './Panel.jsx'

function describe(weeks, periodLabel) {
  const parts = weeks.map((week) =>
    week.hasMovement
      ? `${week.label}: entradas ${formatBRL(week.inCents)}, saídas ${formatBRL(week.outCents)}`
      : `${week.label}: sem movimento`,
  )
  return `Fluxo do caixa de ${periodLabel}. ${parts.join('. ')}.`
}

function Bar({ valueCents, maxCents, barClassName, labelClassName }) {
  return (
    <div className="flex h-full flex-col items-center justify-end gap-1">
      <span
        className={`text-[11px] leading-3.5 font-semibold whitespace-nowrap tabular-nums ${labelClassName}`}
      >
        {valueCents > 0 ? formatBRLCompact(valueCents) : '—'}
      </span>
      <div
        className={`w-7 rounded-t-[10px] rounded-b-sm ${barClassName}`}
        style={{ height: `${barHeightPercent(valueCents, maxCents)}%` }}
      />
    </div>
  )
}

const WEEK_LABELS = ['Semana 1', 'Semana 2', 'Semana 3', 'Semana 4']
const PLACEHOLDER_HEIGHTS = [
  [55, 30],
  [70, 45],
  [40, 60],
  [25, 20],
]

function PlaceholderBars() {
  return PLACEHOLDER_HEIGHTS.map(([inHeight, outHeight], index) => (
    <div key={index} className="flex h-full items-end justify-center gap-1.5">
      {[inHeight, outHeight].map((height, bar) => (
        <Skeleton
          key={bar}
          inline={false}
          className="w-7 rounded-t-[10px] rounded-b-sm"
          style={{ height: `${height}%` }}
        />
      ))}
    </div>
  ))
}

export default function CashFlowChart({ weeks, periodLabel }) {
  const loading = weeks == null
  const maxCents = loading
    ? 0
    : Math.max(0, ...weeks.flatMap((week) => [week.inCents, week.outCents]))
  const labels = loading ? WEEK_LABELS : weeks.map((week) => week.label)

  return (
    <Panel className="flex min-h-[170px] flex-col gap-2.5 px-5 py-4 desktop:min-h-55 desktop:flex-1">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h2 className="m-0 text-base leading-[22px] font-medium">Fluxo do caixa · {periodLabel}</h2>
        <div className="flex gap-4 text-xs text-ink-muted" aria-hidden="true">
          <span className="flex items-center gap-1.5">
            <span className="size-2 rounded-full bg-success" />
            Entradas
          </span>
          <span className="flex items-center gap-1.5">
            <span className="size-2 rounded-full bg-chart-out" />
            Saídas
          </span>
        </div>
      </div>
      <div
        role="img"
        aria-label={
          loading ? `Fluxo do caixa de ${periodLabel}. Carregando.` : describe(weeks, periodLabel)
        }
        className="flex flex-col gap-2.5 desktop:flex-1"
      >
        <div className="grid h-45 grid-cols-4 gap-3 border-b border-line desktop:h-auto desktop:min-h-27.5 desktop:flex-1">
          {loading && <PlaceholderBars />}
          {weeks?.map((week) =>
            week.hasMovement ? (
              <div key={week.week} className="flex h-full items-end justify-center gap-1.5">
                <Bar
                  valueCents={week.inCents}
                  maxCents={maxCents}
                  barClassName="bg-success"
                  labelClassName="text-success"
                />
                <Bar
                  valueCents={week.outCents}
                  maxCents={maxCents}
                  barClassName="bg-chart-out"
                  labelClassName="text-danger"
                />
              </div>
            ) : (
              <div
                key={week.week}
                className="flex h-full items-end justify-center pb-2 text-center text-xs text-ink-muted"
              >
                Sem movimento
              </div>
            ),
          )}
        </div>
        <div className="grid grid-cols-4 gap-3">
          {labels.map((label) => (
            <span key={label} className="text-center text-xs text-ink-muted">
              {label}
            </span>
          ))}
        </div>
      </div>
    </Panel>
  )
}
