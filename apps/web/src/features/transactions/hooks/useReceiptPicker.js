import { useCallback, useEffect, useRef, useState } from 'react'
import { compressImage } from '../../../lib/image.js'
import {
  isImageReceipt,
  receiptFileType,
  validateReceiptSize,
  validateReceiptType,
} from '../utils/receipt.js'

export function useReceiptPicker({ onReady }) {
  const [preparing, setPreparing] = useState(false)
  const [error, setError] = useState('')
  const sequence = useRef(0)
  const mounted = useRef(true)
  const onReadyRef = useRef(onReady)

  useEffect(() => {
    onReadyRef.current = onReady
  }, [onReady])

  useEffect(() => {
    mounted.current = true
    return () => {
      mounted.current = false
      sequence.current += 1
    }
  }, [])

  const pick = useCallback(async (file) => {
    sequence.current += 1
    const current = sequence.current
    setError('')

    const typeError = validateReceiptType(file)
    if (typeError) {
      setPreparing(false)
      setError(typeError)
      return
    }

    let prepared = file
    if (isImageReceipt(receiptFileType(file))) {
      setPreparing(true)
      prepared = await compressImage(file)
      if (!mounted.current || current !== sequence.current) return
      setPreparing(false)
    }

    const sizeError = validateReceiptSize(prepared)
    if (sizeError) {
      setError(sizeError)
      return
    }
    onReadyRef.current(prepared)
  }, [])

  const cancel = useCallback(() => {
    sequence.current += 1
    setPreparing(false)
    setError('')
  }, [])

  return { preparing, error, setError, pick, cancel }
}
