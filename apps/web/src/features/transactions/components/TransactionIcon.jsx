import { ArrowDown, ArrowUp } from 'lucide-react'

const styles = {
  IN: { className: 'bg-success-soft text-success', Icon: ArrowUp },
  OUT: { className: 'bg-out-soft text-danger', Icon: ArrowDown },
  CANTINA: { className: 'bg-cantina-soft text-cantina', Icon: null },
}

const sizes = {
  sm: { box: 'size-7 text-[13px]', icon: 15 },
  md: { box: 'size-8.5 text-sm', icon: 17 },
}

export default function TransactionIcon({ type, size = 'md' }) {
  const { className, Icon } = styles[type]
  const { box, icon } = sizes[size]

  return (
    <span
      aria-hidden="true"
      className={`flex shrink-0 items-center justify-center rounded-full font-bold ${box} ${className}`}
    >
      {Icon ? <Icon size={icon} strokeWidth={2.5} /> : 'C'}
    </span>
  )
}
