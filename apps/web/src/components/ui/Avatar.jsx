const sizes = {
  sm: 'size-6 text-[10px] font-bold',
  md: 'size-9 text-[13px] font-semibold',
  lg: 'size-16 text-xl font-semibold',
}

export default function Avatar({ initials, size = 'md', className = '' }) {
  return (
    <span
      aria-hidden="true"
      className={`flex shrink-0 items-center justify-center rounded-full bg-brand text-on-brand ${sizes[size]} ${className}`}
    >
      {initials}
    </span>
  )
}
