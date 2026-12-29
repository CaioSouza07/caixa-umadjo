import { useRef, useState } from 'react'
import { EMPTY_FIADO, validateFiado } from '../utils/canteenForm.js'

const FIELD_ORDER = ['debtorName', 'description', 'amount']

export function useFiadoFieldsState({ onEdit } = {}) {
  const [values, setValues] = useState(EMPTY_FIADO)
  const [errors, setErrors] = useState({})
  const refs = {
    debtorName: useRef(null),
    description: useRef(null),
    amount: useRef(null),
  }

  const onChange = (name, value) => {
    setValues((current) => ({ ...current, [name]: value }))
    setErrors((current) => (current[name] ? { ...current, [name]: undefined } : current))
    onEdit?.()
  }

  const focusFirstError = (next) => {
    const first = FIELD_ORDER.find((name) => next[name])
    if (first) refs[first].current?.focus()
  }

  const showErrors = (next) => {
    setErrors(next)
    focusFirstError(next)
  }

  const validate = () => {
    const result = validateFiado(values)
    if (!result.fiado) showErrors(result.errors)
    return result.fiado
  }

  const reset = () => {
    setValues(EMPTY_FIADO)
    setErrors({})
  }

  return { values, errors, refs, onChange, validate, setErrors, showErrors, focusFirstError, reset }
}
