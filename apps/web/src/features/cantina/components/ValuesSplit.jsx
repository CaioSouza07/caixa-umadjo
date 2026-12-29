import Skeleton from '../../../components/ui/Skeleton.jsx'
import { formatBRL } from '../../../lib/format.js'

const tones = {
  default: 'bg-frame text-ink',
  owed: 'bg-owed-soft text-owed',
}

export default function ValuesSplit({ items }) {
  return (
    <dl className="m-0 grid grid-cols-2 gap-2">
      {items.map(({ label, cents, tone = 'default' }) => (
        <div key={label} className={`flex min-w-0 flex-col rounded-field px-3 py-2.5 ${tones[tone]}`}>
          <dt className="text-xs">{label}</dt>
          <dd className="m-0 text-lg leading-6 font-semibold whitespace-nowrap tabular-nums">
            {cents == null ? <Skeleton className="w-20" /> : formatBRL(cents)}
          </dd>
        </div>
      ))}
    </dl>
  )
}
