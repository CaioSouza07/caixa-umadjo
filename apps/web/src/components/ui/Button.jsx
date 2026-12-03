import Spinner from './Spinner.jsx'

const variants = {
  primary:
    'bg-brand text-on-brand hover:opacity-85 disabled:bg-disabled disabled:text-ink-disabled disabled:opacity-100',
  secondary:
    'bg-card text-ink border border-line hover:opacity-85 disabled:text-ink-disabled disabled:opacity-100',
}

const sizes = {
  sm: 'h-10 px-4 text-[13px]',
  md: 'h-12 px-5 text-sm',
  lg: 'h-13 px-5 text-[15px]',
}

export default function Button({
  as: Component = 'button',
  variant = 'primary',
  size = 'md',
  loading = false,
  fullWidth = false,
  disabled = false,
  className = '',
  children,
  ...props
}) {
  const buttonProps =
    Component === 'button'
      ? { type: 'button', disabled: disabled || loading, 'aria-busy': loading || undefined }
      : {}

  return (
    <Component
      {...buttonProps}
      className={`inline-flex items-center justify-center gap-2 whitespace-nowrap rounded-full font-semibold transition active:scale-[0.98] disabled:cursor-not-allowed ${sizes[size]} ${variants[variant]} ${fullWidth ? 'w-full' : ''} ${className}`}
      {...props}
    >
      {loading && <Spinner />}
      {children}
    </Component>
  )
}
