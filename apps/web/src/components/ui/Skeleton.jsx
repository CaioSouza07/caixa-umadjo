export default function Skeleton({ className = '', style }) {
  return (
    <span
      aria-hidden="true"
      style={style}
      className={`inline-block h-[0.8em] max-w-full rounded-md bg-line align-middle in-aria-busy:motion-safe:animate-pulse ${className}`}
    />
  )
}
