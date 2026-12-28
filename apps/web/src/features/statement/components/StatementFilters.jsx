import { Search } from 'lucide-react'
import Pill from '../../../components/ui/Pill.jsx'

const TYPE_FILTERS = [
  { value: '', label: 'Todos' },
  { value: 'IN', label: 'Entradas' },
  { value: 'OUT', label: 'Saídas' },
  { value: 'CANTINA', label: 'Cantina' },
]

const SEARCH_LABEL = 'Buscar por descrição ou valor'

export default function StatementFilters({ search, onSearchChange, type, onTypeChange }) {
  return (
    <div className="flex flex-col gap-3 desktop:flex-row desktop:items-center desktop:justify-between">
      <div className="relative desktop:w-80">
        <Search
          size={18}
          aria-hidden="true"
          className="pointer-events-none absolute top-1/2 left-3.5 -translate-y-1/2 text-ink-muted"
        />
        <input
          type="search"
          value={search}
          onChange={(event) => onSearchChange(event.target.value)}
          aria-label={SEARCH_LABEL}
          placeholder={SEARCH_LABEL}
          autoComplete="off"
          className="box-border h-12 w-full rounded-field border border-field bg-card pr-3.5 pl-11 text-base text-ink"
        />
      </div>
      <div role="group" aria-label="Filtrar por tipo" className="flex flex-wrap gap-2">
        {TYPE_FILTERS.map((filter) => (
          <Pill
            key={filter.value}
            pressed={type === filter.value}
            onClick={() => onTypeChange(filter.value)}
          >
            {filter.label}
          </Pill>
        ))}
      </div>
    </div>
  )
}
