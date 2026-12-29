import { http } from '../../../lib/http.js'
import { uploadFileName } from '../utils/receipt.js'

function queryString(params = {}) {
  const search = new URLSearchParams()
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') search.set(key, String(value))
  })
  const query = search.toString()
  return query ? `?${query}` : ''
}

function transactionPath(id) {
  return `/transactions/${encodeURIComponent(id)}`
}

function toRequest({ date, description, type, amountCents }) {
  return { date, description, type, amountCents }
}

export function listTransactions(params) {
  return http(`/transactions${queryString(params)}`)
}

export function getTransaction(id) {
  return http(transactionPath(id))
}

export function createTransaction(data) {
  return http('/transactions', { method: 'POST', body: toRequest(data) })
}

export function updateTransaction(id, data) {
  return http(transactionPath(id), { method: 'PUT', body: toRequest(data) })
}

export function deleteTransaction(id) {
  return http(transactionPath(id), { method: 'DELETE' })
}

export function uploadReceipt(id, file) {
  const form = new FormData()
  form.append('file', file, uploadFileName(file.name))
  return http(`${transactionPath(id)}/receipt`, { method: 'PUT', body: form })
}

export function deleteReceipt(id) {
  return http(`${transactionPath(id)}/receipt`, { method: 'DELETE' })
}

export function getReceiptContent(receiptId) {
  return http(`/attachments/${encodeURIComponent(receiptId)}/content`, { responseType: 'blob' })
}

export function getSummary(from, to) {
  return http(`/transactions/summary${queryString({ from, to })}`)
}

export const MAX_PAGE_SIZE = 200

export async function listAllTransactions(params) {
  const items = []
  for (let page = 0; ; page += 1) {
    const response = await listTransactions({ ...params, page, size: MAX_PAGE_SIZE })
    items.push(...response.items)
    if (response.items.length < MAX_PAGE_SIZE || page + 1 >= response.totalPages) return items
  }
}
