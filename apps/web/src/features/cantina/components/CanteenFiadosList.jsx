import Avatar from '../../../components/ui/Avatar.jsx'
import Tag from '../../../components/ui/Tag.jsx'
import { formatBRL, initials } from '../../../lib/format.js'
import { fiadoTag } from '../utils/canteen.js'

export default function CanteenFiadosList({ fiados, onSelect }) {
  if (fiados.length === 0) {
    return (
      <p className="m-0 py-6 text-center text-[13px] text-ink-muted">Ninguém pegou fiado nessa cantina.</p>
    )
  }

  return (
    <ul className="m-0 flex list-none flex-col gap-2 p-0">
      {fiados.map((fiado) => {
        const tag = fiadoTag(fiado)
        return (
          <li key={fiado.id}>
            <button
              type="button"
              aria-haspopup="dialog"
              onClick={() => onSelect(fiado)}
              className="flex w-full items-center gap-3 rounded-field border-0 bg-frame p-3 text-left text-ink transition-colors hover:bg-chip"
            >
              <Avatar initials={initials(fiado.debtorName)} />
              <span className="flex min-w-0 flex-1 flex-col">
                <span className="truncate text-sm font-semibold">{fiado.debtorName}</span>
                <span className="truncate text-xs text-ink-muted">{fiado.description}</span>
              </span>
              <span className="flex shrink-0 flex-col items-end gap-1">
                <span className="text-sm font-semibold whitespace-nowrap tabular-nums">
                  {formatBRL(fiado.amountCents)}
                </span>
                <Tag tone={tag.tone}>{tag.label}</Tag>
              </span>
            </button>
          </li>
        )
      })}
    </ul>
  )
}
