import { ApiError } from '../../../lib/http.js'
import { parseDecimalBR } from '../../../lib/format.js'
import { UNEXPECTED_ERROR } from '../../transactions/utils/formErrors.js'
import { normalizeName } from './debtorName.js'

export const MAX_AMOUNT_CENTS = 999_999_999
export const MAX_TEXT_LENGTH = 80
export const DEFAULT_EVENT_NAME = 'Culto de jovens'

export const MESSAGES = {
  eventName: 'Informe o nome do evento.',
  date: 'Informe a data da cantina.',
  futureDate: 'A data não pode ser no futuro.',
  received: 'Informe um valor válido, por exemplo 245,00.',
  maxAmount: 'O valor máximo é R$ 9.999.999,99.',
  pendingFiado: 'Há um fiado preenchido que não foi adicionado. Toque em "Adicionar à lista" ou apague os campos.',
  receivedOrFiados: 'Informe o valor recebido ou adicione pelo menos um fiado.',
  debtorName: 'Informe o nome de quem pegou fiado.',
  fiadoAmount: 'Informe o valor do fiado.',
}

export const EMPTY_FIADO = { debtorName: '', description: '', amount: '' }

const ISO_DATE = /^\d{4}-\d{2}-\d{2}$/

export function parseReceived(text) {
  if (String(text ?? '').trim() === '') return { cents: 0, error: null }
  const cents = parseDecimalBR(text)
  if (cents == null) return { cents: 0, error: MESSAGES.received }
  if (cents > MAX_AMOUNT_CENTS) return { cents: 0, error: MESSAGES.maxAmount }
  return { cents, error: null }
}

export function isFiadoStarted({ debtorName, description, amount }) {
  return [debtorName, description, amount].some((value) => String(value ?? '').trim() !== '')
}

export function validateFiado({ debtorName, description, amount }) {
  const errors = {}
  const name = normalizeName(debtorName)
  if (!name) errors.debtorName = MESSAGES.debtorName

  const cents = parseDecimalBR(amount)
  if (cents == null || cents <= 0) errors.amount = MESSAGES.fiadoAmount
  else if (cents > MAX_AMOUNT_CENTS) errors.amount = MESSAGES.maxAmount

  if (Object.keys(errors).length > 0) return { errors, fiado: null }
  return {
    errors,
    fiado: { debtorName: name, description: normalizeName(description), amountCents: cents },
  }
}

export function validateCanteen({ name, date, received, drafts, pendingFiado, today }) {
  if (!normalizeName(name)) return { field: 'name', message: MESSAGES.eventName }
  if (!ISO_DATE.test(date ?? '')) return { field: 'date', message: MESSAGES.date }
  if (date > today) return { field: 'date', message: MESSAGES.futureDate }
  const parsed = parseReceived(received)
  if (parsed.error) return { field: 'received', message: parsed.error }
  if (isFiadoStarted(pendingFiado)) return { field: 'pendingFiado', message: MESSAGES.pendingFiado }
  if (parsed.cents === 0 && drafts.length === 0) {
    return { field: 'received', message: MESSAGES.receivedOrFiados }
  }
  return null
}

export function canteenRequest({ name, date, received, drafts }) {
  return {
    name: normalizeName(name),
    date,
    receivedCents: parseReceived(received).cents,
    fiados: drafts.map(({ debtorName, description, amountCents }) => ({
      debtorName,
      description,
      amountCents,
    })),
  }
}

const CANTEEN_FIELDS = {
  name: 'name',
  date: 'date',
  receivedCents: 'received',
  receivedOrFiados: 'received',
}

const CANTEEN_FIELD_ORDER = ['name', 'date', 'received']

const FIADO_FIELDS = {
  debtorName: 'debtorName',
  description: 'description',
  amountCents: 'amount',
}

const FIADO_FIELD_ORDER = ['debtorName', 'description', 'amount']

const DRAFT_FIELD = /^fiados\[(\d+)\](?:\.(\w+))?$/

function badRequestDetails(error) {
  return error.status === 400 && Array.isArray(error.details) ? error.details : []
}

function firstByField(details, fieldMap, order) {
  const byField = new Map()
  const unmapped = []
  details.forEach(({ field, message }) => {
    const target = fieldMap[field]
    if (!target) unmapped.push({ field, message })
    else if (!byField.has(target)) byField.set(target, message)
  })
  const fieldErrors = [...byField]
    .map(([field, message]) => ({ field, message }))
    .sort((a, b) => order.indexOf(a.field) - order.indexOf(b.field))
  return { fieldErrors, unmapped }
}

export function mapCanteenApiError(error) {
  if (!(error instanceof ApiError)) return { fieldErrors: [], draftErrors: [], formError: UNEXPECTED_ERROR }

  const { fieldErrors, unmapped } = firstByField(badRequestDetails(error), CANTEEN_FIELDS, CANTEEN_FIELD_ORDER)
  const draftErrors = []
  const rest = []
  unmapped.forEach(({ field, message }) => {
    const match = DRAFT_FIELD.exec(field ?? '')
    if (!match) rest.push(message)
    else if (!draftErrors.some((item) => item.index === Number(match[1]))) {
      draftErrors.push({ index: Number(match[1]), message })
    }
  })
  draftErrors.sort((a, b) => a.index - b.index)

  if (fieldErrors.length === 0 && draftErrors.length === 0) {
    return { fieldErrors, draftErrors, formError: rest[0] || error.message || UNEXPECTED_ERROR }
  }
  return { fieldErrors, draftErrors, formError: rest[0] ?? '' }
}

export function mapFiadoApiError(error) {
  if (!(error instanceof ApiError)) return { fieldErrors: [], formError: UNEXPECTED_ERROR }
  const { fieldErrors, unmapped } = firstByField(badRequestDetails(error), FIADO_FIELDS, FIADO_FIELD_ORDER)
  if (fieldErrors.length === 0) {
    return { fieldErrors, formError: unmapped[0]?.message || error.message || UNEXPECTED_ERROR }
  }
  return { fieldErrors, formError: unmapped[0]?.message ?? '' }
}

export function apiErrorMessage(error) {
  return error instanceof ApiError ? error.message : UNEXPECTED_ERROR
}

export function isStaleFiadoError(error) {
  return error instanceof ApiError && (error.status === 409 || error.status === 404)
}

export function isNotFoundError(error) {
  return error instanceof ApiError && (error.status === 404 || error.status === 400)
}
