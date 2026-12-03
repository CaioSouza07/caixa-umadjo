import { Construction } from 'lucide-react'

export default function ComingSoonPage({ title }) {
  return (
    <section className="flex flex-1 flex-col items-center justify-center gap-3 rounded-panel bg-card p-8 text-center">
      <Construction size={32} className="text-ink-muted" aria-hidden="true" />
      <h1 className="m-0 text-2xl leading-[30px] font-bold">{title}</h1>
      <p className="m-0 text-sm text-ink-muted">Em construção</p>
    </section>
  )
}
