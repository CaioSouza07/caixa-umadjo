import { FileText } from 'lucide-react'
import { Link } from 'react-router'
import Button from '../../../components/ui/Button.jsx'
import Skeleton from '../../../components/ui/Skeleton.jsx'
import { formatBRL } from '../../../lib/format.js'
import Panel from './Panel.jsx'

function Row({ label, loading, children, className = '' }) {
  return (
    <div className="flex justify-between gap-2 text-[13px]">
      <dt className="text-ink-muted">{label}</dt>
      <dd className={`m-0 font-semibold whitespace-nowrap tabular-nums ${className}`}>
        {loading ? <Skeleton className="w-20" /> : children}
      </dd>
    </div>
  )
}

export default function ClosingCard({ periodLabel, closing }) {
  const loading = closing == null

  return (
    <Panel className="flex flex-col gap-2 px-5 py-4">
      <div className="flex items-center justify-between gap-2">
        <h2 className="m-0 text-base leading-[22px] font-medium">Fechamento</h2>
        <span className="flex h-8 items-center rounded-full border border-line px-3 text-xs whitespace-nowrap">
          {periodLabel}
        </span>
      </div>
      <dl className="m-0 flex flex-col gap-2">
        <Row label="Saldo inicial" loading={loading}>
          {!loading && formatBRL(closing.openingCents)}
        </Row>
        <Row label="Entradas" loading={loading} className="text-success">
          {!loading && `+ ${formatBRL(closing.inCents)}`}
        </Row>
        <Row label="Saídas" loading={loading} className="text-danger">
          {!loading && `\u2212 ${formatBRL(closing.outCents)}`}
        </Row>
        <div className="flex items-baseline justify-between gap-2 border-t border-line pt-2">
          <dt className="text-sm font-medium">Saldo final</dt>
          <dd className="m-0 text-lg font-semibold whitespace-nowrap tabular-nums">
            {loading ? <Skeleton className="w-28" /> : formatBRL(closing.closingCents)}
          </dd>
        </div>
      </dl>
      <Button
        as={Link}
        to="/relatorio"
        variant="secondary"
        size="sm"
        className="self-end no-underline"
      >
        <FileText size={16} aria-hidden="true" />
        Gerar relatório
      </Button>
    </Panel>
  )
}
