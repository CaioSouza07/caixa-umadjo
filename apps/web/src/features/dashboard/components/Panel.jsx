export default function Panel({ as: Component = 'section', className = '', children, ...props }) {
  return (
    <Component className={`box-border rounded-panel bg-card ${className}`} {...props}>
      {children}
    </Component>
  )
}
