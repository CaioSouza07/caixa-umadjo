import { useEffect, useRef } from 'react'
import Alert from '../../../components/ui/Alert.jsx'
import Button from '../../../components/ui/Button.jsx'
import TransactionList, {
  TransactionListPlaceholder,
} from '../../transactions/components/TransactionList.jsx'

const PLACEHOLDER_ROWS = 6

function emptyMessage(search) {
  return search
    ? `Nenhum lançamento encontrado para "${search}" nesse período.`
    : 'Nenhum lançamento nesse período.'
}

function countText(shown, total) {
  return `Mostrando ${shown} de ${total} ${total === 1 ? 'lançamento' : 'lançamentos'}.`
}

export default function StatementResults({
  items,
  totalItems,
  hasMore,
  search,
  loadingMore,
  loadMoreError,
  onLoadMore,
  onSelect,
}) {
  const containerRef = useRef(null)
  const focusFrom = useRef(null)

  useEffect(() => {
    const index = focusFrom.current
    if (index == null || items == null || items.length <= index) return
    focusFrom.current = null
    containerRef.current?.querySelectorAll('ul button')[index]?.focus()
  }, [items])

  const loadMore = () => {
    focusFrom.current = items.length
    onLoadMore()
  }

  let content
  if (items == null) content = <TransactionListPlaceholder count={PLACEHOLDER_ROWS} />
  else if (items.length === 0) {
    content = <p className="m-0 py-6 text-center text-[13px] text-ink-muted">{emptyMessage(search)}</p>
  } else content = <TransactionList transactions={items} onSelect={onSelect} />

  return (
    <section aria-labelledby="statement-results" className="flex flex-col gap-3" ref={containerRef}>
      <h2 id="statement-results" className="sr-only">
        Lançamentos
      </h2>
      {content}
      {items != null && items.length > 0 && (
        <div className="flex flex-col items-center gap-2">
          <p aria-live="polite" className="m-0 text-xs text-ink-muted">
            {countText(items.length, totalItems)}
          </p>
          {loadMoreError && (
            <Alert className="self-stretch">Não foi possível carregar mais lançamentos.</Alert>
          )}
          {hasMore && (
            <Button
              variant="secondary"
              size="sm"
              loading={loadingMore}
              keepFocusWhileLoading
              onClick={loadMore}
              className="max-desktop:h-11 max-desktop:w-full"
            >
              Carregar mais
            </Button>
          )}
        </div>
      )}
    </section>
  )
}
