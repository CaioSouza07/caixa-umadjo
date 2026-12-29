import { useMemo } from 'react'
import { useTransactions } from '../../transactions/hooks/useTransactions.js'
import * as api from '../api/canteensApi.js'

function withRefresh(call, refresh) {
  return async (...args) => {
    const result = await call(...args)
    refresh()
    return result
  }
}

export function useCanteenActions() {
  const { refresh } = useTransactions()

  return useMemo(
    () => ({
      refresh,
      createCanteen: withRefresh(api.createCanteen, refresh),
      addFiado: withRefresh(api.addFiado, refresh),
      receiveFiado: withRefresh(api.receiveFiado, refresh),
      forgiveFiado: withRefresh(api.forgiveFiado, refresh),
      receiveAll: withRefresh(api.receiveAll, refresh),
      forgiveAll: withRefresh(api.forgiveAll, refresh),
    }),
    [refresh],
  )
}
