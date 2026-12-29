import { appDateISO } from '../../../lib/date.js'
import { formatBRL, formatDateBR, formatDayMonthBR } from '../../../lib/format.js'

export const CANTEEN_YEARS = 3

export function canteenYears(currentYear) {
  return Array.from({ length: CANTEEN_YEARS }, (_, index) => currentYear - index)
}

function plural(count, singular, pluralForm) {
  return `${count} ${count === 1 ? singular : pluralForm}`
}

export function fiadosCountText(count) {
  return plural(count, 'fiado', 'fiados')
}

export function peopleText(count) {
  return count === 1 ? '1 pessoa devendo' : `${count} pessoas devendo`
}

export function canteenLine({ date, receivedCents, openFiadosCents }) {
  const received = `${formatDateBR(date)} · ${formatBRL(receivedCents)} recebido`
  return openFiadosCents > 0 ? `${received} + ${formatBRL(openFiadosCents)} fiado` : received
}

export function canteenTag({ openCount, resolvedCount }) {
  if (openCount > 0) return { tone: 'owed', label: `${fiadosCountText(openCount)} em aberto` }
  if (resolvedCount > 0) return { tone: 'success', label: 'Fiados resolvidos' }
  return { tone: 'neutral', label: 'Sem fiados' }
}

export function fiadoTag({ status, resolvedAt }) {
  if (status === 'PAID') {
    return { tone: 'success', label: `Pago ${formatDayMonthBR(appDateISO(resolvedAt))}` }
  }
  if (status === 'FORGIVEN') return { tone: 'neutral', label: 'Perdoado' }
  return { tone: 'owed', label: 'Em aberto' }
}

export function canteenEventLine(name, date) {
  return `${name} · ${formatDateBR(date)}`
}

export function debtorLine({ openCount, canteenCount }) {
  return `${fiadosCountText(openCount)} em ${plural(canteenCount, 'cantina', 'cantinas')}`
}

export function openFiadosTotals(openFiados) {
  return {
    count: openFiados.length,
    totalCents: openFiados.reduce((total, fiado) => total + fiado.amountCents, 0),
    canteenCount: new Set(openFiados.map((fiado) => fiado.canteenId)).size,
  }
}

export function openFiadosLine({ count, canteenCount }) {
  const open = `${count === 1 ? '1 fiado em aberto' : `${count} fiados em aberto`}`
  return `${open} em ${plural(canteenCount, 'cantina', 'cantinas')}`
}

export function canteenSavedMessage(receivedCents, fiadosCount) {
  const parts = ['Cantina salva']
  if (receivedCents > 0) parts.push(`${formatBRL(receivedCents)} no caixa`)
  if (fiadosCount > 0) parts.push(fiadosCountText(fiadosCount))
  return `${parts.join(' · ')}.`
}

export function fiadoAddedMessage(amountCents, name) {
  return `Fiado de ${formatBRL(amountCents)} anotado para ${name}.`
}

export function receivedMessage(amountCents, name) {
  return `${formatBRL(amountCents)} recebido de ${name}.`
}

export function forgivenMessage(amountCents, name) {
  return `Fiado de ${name} perdoado (${formatBRL(amountCents)}).`
}

export function sumDrafts(drafts) {
  return drafts.reduce((total, draft) => total + draft.amountCents, 0)
}

export function topDebtors(debtors, limit = 3) {
  return debtors.slice(0, limit)
}
