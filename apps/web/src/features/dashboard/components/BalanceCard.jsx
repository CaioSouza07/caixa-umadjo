import { Plus } from 'lucide-react'
import Button from '../../../components/ui/Button.jsx'
import Skeleton from '../../../components/ui/Skeleton.jsx'
import { formatBRL } from '../../../lib/format.js'

export default function BalanceCard({ balanceCents, onNewTransaction }) {
  return (
    <div className="flex flex-col items-center gap-2.5 rounded-panel bg-linear-to-b from-line to-frame to-70% p-3.5">
      <span className="text-[13px] text-ink-muted">Saldo do caixa</span>
      <span className="text-[32px] leading-[38px] font-medium tracking-tight whitespace-nowrap tabular-nums">
        {balanceCents == null ? <Skeleton className="w-48" /> : formatBRL(balanceCents)}
      </span>
      <Button size="lg" fullWidth onClick={onNewTransaction}>
        <Plus size={20} aria-hidden="true" />
        Novo lançamento
      </Button>
    </div>
  )
}
