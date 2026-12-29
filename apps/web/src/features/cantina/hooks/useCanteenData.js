import { useCallback } from 'react'
import { getCanteen, getDebtor, listCanteens, listOpenDebtors } from '../api/canteensApi.js'
import { useVersionedFetch } from './useVersionedFetch.js'

export function useCanteens(year) {
  const load = useCallback(() => listCanteens(year), [year])
  return useVersionedFetch(`canteens|${year}`, load)
}

export function useCanteen(id) {
  const load = useCallback(() => getCanteen(id), [id])
  return useVersionedFetch(id ? `canteen|${id}` : null, load)
}

export function useOpenDebtors() {
  return useVersionedFetch('debtors|open', listOpenDebtors)
}

export function useDebtor(id) {
  const load = useCallback(() => getDebtor(id), [id])
  return useVersionedFetch(id ? `debtor|${id}` : null, load)
}
