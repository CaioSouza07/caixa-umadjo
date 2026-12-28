import { ApiError } from '../../../lib/http.js'

export const UNEXPECTED_ERROR = 'Erro inesperado. Tente novamente.'

export const API_FIELDS = {
  amountCents: 'amount',
  description: 'description',
  date: 'date',
}

const FIELD_ORDER = ['amount', 'description', 'date']

export function mapApiError(error, fieldMap = API_FIELDS) {
  if (!(error instanceof ApiError)) return { fieldErrors: [], formError: UNEXPECTED_ERROR }

  const details = error.status === 400 && Array.isArray(error.details) ? error.details : []
  const byField = new Map()
  const unmapped = []

  details.forEach(({ field, message }) => {
    const target = fieldMap[field]
    if (!target) unmapped.push(message)
    else if (!byField.has(target)) byField.set(target, message)
  })

  const fieldErrors = [...byField]
    .map(([field, message]) => ({ field, message }))
    .sort((a, b) => FIELD_ORDER.indexOf(a.field) - FIELD_ORDER.indexOf(b.field))

  if (fieldErrors.length === 0) {
    return { fieldErrors, formError: unmapped[0] || error.message || UNEXPECTED_ERROR }
  }

  return { fieldErrors, formError: unmapped[0] ?? '' }
}
