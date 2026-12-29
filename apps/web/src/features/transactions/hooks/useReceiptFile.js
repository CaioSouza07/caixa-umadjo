import { useCallback, useEffect, useRef, useState } from 'react'
import { ApiError } from '../../../lib/http.js'
import { getReceiptContent } from '../api/transactionsApi.js'
import { UNEXPECTED_ERROR } from '../utils/formErrors.js'

export function useReceiptFile(receipt, { preload }) {
  const [state, setState] = useState({ status: 'idle', url: null, error: '' })
  const generation = useRef(0)
  const urlRef = useRef(null)
  const pending = useRef(null)

  const load = useCallback(() => {
    if (urlRef.current) return Promise.resolve(urlRef.current)
    if (pending.current) return pending.current

    const current = generation.current
    setState({ status: 'loading', url: null, error: '' })
    pending.current = getReceiptContent(receipt.id)
      .then((blob) => {
        if (current !== generation.current) return null
        const url = URL.createObjectURL(blob)
        urlRef.current = url
        setState({ status: 'ready', url, error: '' })
        return url
      })
      .catch((error) => {
        if (current !== generation.current) return null
        setState({
          status: 'error',
          url: null,
          error: error instanceof ApiError ? error.message : UNEXPECTED_ERROR,
        })
        return null
      })
      .finally(() => {
        if (current === generation.current) pending.current = null
      })
    return pending.current
  }, [receipt.id])

  useEffect(() => {
    if (preload) load()
    return () => {
      generation.current += 1
      pending.current = null
      if (urlRef.current) URL.revokeObjectURL(urlRef.current)
      urlRef.current = null
    }
  }, [load, preload])

  return { ...state, load }
}
