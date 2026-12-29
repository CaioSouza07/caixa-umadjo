import { http } from '../../../lib/http.js'

const segment = (id) => encodeURIComponent(id)

export function listCanteens(year) {
  return http(`/canteens?year=${segment(year)}`)
}

export function getCanteen(id) {
  return http(`/canteens/${segment(id)}`)
}

export function createCanteen({ name, date, receivedCents, fiados }) {
  return http('/canteens', { method: 'POST', body: { name, date, receivedCents, fiados } })
}

export function addFiado(canteenId, { debtorName, description, amountCents }) {
  return http(`/canteens/${segment(canteenId)}/fiados`, {
    method: 'POST',
    body: { debtorName, description, amountCents },
  })
}

export function listOpenDebtors() {
  return http('/debtors?status=open')
}

export function suggestDebtors(q) {
  return http(`/debtors/suggestions?q=${encodeURIComponent(q)}`)
}

export function getDebtor(id) {
  return http(`/debtors/${segment(id)}`)
}

export function receiveFiado(id) {
  return http(`/fiados/${segment(id)}/receive`, { method: 'POST' })
}

export function forgiveFiado(id) {
  return http(`/fiados/${segment(id)}/forgive`, { method: 'POST' })
}

export function receiveAll(debtorId) {
  return http(`/debtors/${segment(debtorId)}/receive-all`, { method: 'POST' })
}

export function forgiveAll(debtorId) {
  return http(`/debtors/${segment(debtorId)}/forgive-all`, { method: 'POST' })
}
