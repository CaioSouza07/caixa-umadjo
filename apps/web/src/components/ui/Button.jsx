import Spinner from './Spinner.jsx'

const variants = {
  primary:
    'bg-brand text-on-brand hover:opacity-85 disabled:bg-disabled disabled:text-ink-disabled disabled:opacity-100 aria-disabled:bg-disabled aria-disabled:text-ink-disabled aria-disabled:opacity-100',
  secondary:
    'bg-card text-ink border border-line hover:opacity-85 disabled:text-ink-disabled disabled:opacity-100 aria-disabled:text-ink-disabled aria-disabled:opacity-100',
  success:
    'bg-success text-on-brand hover:opacity-85 disabled:bg-disabled disabled:text-ink-disabled disabled:opacity-100 aria-disabled:opacity-100',
  danger:
    'bg-danger text-on-brand hover:opacity-85 disabled:bg-disabled disabled:text-ink-disabled disabled:opacity-100 aria-disabled:opacity-100',
  dangerOutline:
    'bg-card text-danger border border-line hover:opacity-85 disabled:text-ink-disabled disabled:opacity-100 aria-disabled:opacity-100',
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
  keepFocusWhileLoading = false,
  fullWidth = false,
  disabled = false,
  className = '',
  onClick,
  children,
  ...props
}) {
  const isButton = Component === 'button'
  const softDisabled = isButton && loading && keepFocusWhileLoading
  const buttonProps = isButton
    ? {
        type: 'button',
        disabled: disabled || (loading && !keepFocusWhileLoading),
        'aria-busy': loading || undefined,
        'aria-disabled': softDisabled || undefined,
      }
    : {}

  return (
    <Component
      {...buttonProps}
      className={`inline-flex items-center justify-center gap-2 whitespace-nowrap rounded-full font-semibold transition active:scale-[0.98] disabled:cursor-not-allowed aria-disabled:cursor-not-allowed ${sizes[size]} ${variants[variant]} ${fullWidth ? 'w-full' : ''} ${className}`}
      {...props}
      onClick={softDisabled ? (event) => event.preventDefault() : onClick}
    >
      {loading && <Spinner />}
      {children}
    </Component>
  )
}
