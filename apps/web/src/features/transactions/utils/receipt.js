import { ApiError } from '../../../lib/http.js'
import { UNEXPECTED_ERROR } from './formErrors.js'

export const RECEIPT_ACCEPT = 'application/pdf,image/jpeg,image/png'
export const MAX_RECEIPT_BYTES = 5 * 1024 * 1024
export const MAX_UPLOAD_NAME_BYTES = 200

export const RECEIPT_TYPE_MESSAGE = 'Envie um arquivo PDF, JPG ou PNG.'
export const RECEIPT_SIZE_MESSAGE = 'O arquivo pode ter no máximo 5 MB.'
export const RECEIPT_EMPTY_MESSAGE = 'Selecione um arquivo.'
export const RECEIPT_NOT_FOUND_MESSAGE = 'Comprovante não encontrado'

const TYPES_BY_EXTENSION = {
  pdf: 'application/pdf',
  jpg: 'image/jpeg',
  jpeg: 'image/jpeg',
  png: 'image/png',
}

const ALLOWED_TYPES = new Set(Object.values(TYPES_BY_EXTENSION))

export function receiptFileType(file) {
  if (ALLOWED_TYPES.has(file.type)) return file.type
  if (file.type) return null
  const extension = file.name.split('.').pop()?.toLowerCase()
  return TYPES_BY_EXTENSION[extension] ?? null
}

export function isImageReceipt(contentType) {
  return contentType === 'image/jpeg' || contentType === 'image/png'
}

export function validateReceiptType(file) {
  return receiptFileType(file) ? '' : RECEIPT_TYPE_MESSAGE
}

export function validateReceiptSize(file) {
  if (file.size === 0) return RECEIPT_EMPTY_MESSAGE
  return file.size > MAX_RECEIPT_BYTES ? RECEIPT_SIZE_MESSAGE : ''
}

function utf8Length(text) {
  return new TextEncoder().encode(text).length
}

export function uploadFileName(name, maxBytes = MAX_UPLOAD_NAME_BYTES) {
  if (utf8Length(name) <= maxBytes) return name
  const dot = name.lastIndexOf('.')
  const extension = dot > 0 && name.length - dot <= 6 ? name.slice(dot) : ''
  const base = [...name.slice(0, name.length - extension.length)]
  while (base.length > 0 && utf8Length(base.join('') + extension) > maxBytes) base.pop()
  return base.join('').trimEnd() + extension
}

export function receiptErrorMessage(error) {
  if (!(error instanceof ApiError)) return UNEXPECTED_ERROR
  if (error.status === 400 && Array.isArray(error.details)) {
    const fileError = error.details.find(({ field }) => field === 'file')
    if (fileError?.message) return fileError.message
  }
  return error.message || UNEXPECTED_ERROR
}

export function isReceiptAlreadyRemoved(error) {
  return error instanceof ApiError && error.status === 404 && error.message === RECEIPT_NOT_FOUND_MESSAGE
}

export function hasReceiptFile(receipt) {
  return Boolean(receipt) && !receipt.archivedIn
}

export const RECEIPT_UPLOAD_FAILED =
  'Lançamento salvo, mas o comprovante não foi enviado. Anexe pelo detalhe.'

export function receiptChange(savedReceipt, selected) {
  if (selected?.kind === 'new') return 'upload'
  if (!selected && savedReceipt) return 'remove'
  return null
}
