import { http } from '../../../lib/http.js'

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

export function getSummary(from, to) {
  return http(`/transactions/summary${queryString({ from, to })}`)
}
