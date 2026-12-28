export default function Skeleton({ inline = true, className = '', style }) {
  return (
    <span
      aria-hidden="true"
      style={style}
      className={`inline-block max-w-full bg-line align-middle in-aria-busy:motion-safe:animate-pulse ${
        inline ? 'h-[0.8em] rounded-md' : ''
      } ${className}`}
    />
  )
}
