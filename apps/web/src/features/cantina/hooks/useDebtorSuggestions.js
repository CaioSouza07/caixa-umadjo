import { useEffect, useState } from 'react'
import { useDebouncedValue } from '../../statement/hooks/useDebouncedValue.js'
import { suggestDebtors } from '../api/canteensApi.js'
import { nameKey, normalizeName } from '../utils/debtorName.js'

export const SUGGESTIONS_DEBOUNCE_MS = 250

export function useDebtorSuggestions(name) {
  const query = normalizeName(name)
  const debounced = useDebouncedValue(query, SUGGESTIONS_DEBOUNCE_MS)
  const [result, setResult] = useState(null)

  useEffect(() => {
    let active = true
    suggestDebtors(debounced)
      .then((items) => {
        if (active) setResult({ key: nameKey(debounced), items, failed: false })
      })
      .catch(() => {
        if (active) setResult({ key: nameKey(debounced), items: [], failed: true })
      })
    return () => {
      active = false
    }
  }, [debounced])

  const settled = result != null && result.key === nameKey(query)

  return {
    items: result?.items ?? [],
    settled: settled && !result.failed,
  }
}
