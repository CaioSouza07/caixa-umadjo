import { daysInMonth, monthKey } from '../../../lib/date.js'

export const WEEKS = [
  { week: 1, label: 'Semana 1', firstDay: 1, lastDay: 7 },
  { week: 2, label: 'Semana 2', firstDay: 8, lastDay: 14 },
  { week: 3, label: 'Semana 3', firstDay: 15, lastDay: 21 },
  { week: 4, label: 'Semana 4', firstDay: 22, lastDay: 31 },
]

export const BAR_MAX_PERCENT = 80
export const BAR_MIN_PERCENT = 2

export function isIncome(transaction) {
  return transaction.type === 'IN' || transaction.type === 'CANTINA'
}

export function signedAmount(transaction) {
  return isIncome(transaction) ? transaction.amountCents : -transaction.amountCents
}

function sumBy(transactions, predicate) {
  return transactions.reduce(
    (total, transaction) => (predicate(transaction) ? total + transaction.amountCents : total),
    0,
  )
}

function inMonth(transaction, year, month) {
  return transaction.date.startsWith(`${monthKey(year, month)}-`)
}

function dayOf(transaction) {
  return Number(transaction.date.slice(8, 10))
}

export function computeBalance(transactions, initialCents) {
  return transactions.reduce(
    (total, transaction) => total + signedAmount(transaction),
    initialCents,
  )
}

export function monthTotals(transactions, year, month) {
  const monthly = transactions.filter((transaction) => inMonth(transaction, year, month))
  return {
    inCents: sumBy(monthly, isIncome),
    outCents: sumBy(monthly, (transaction) => transaction.type === 'OUT'),
    cantinaCents: sumBy(monthly, (transaction) => transaction.type === 'CANTINA'),
  }
}

export function weeklyFlow(transactions, year, month) {
  const lastDayOfMonth = daysInMonth(year, month)
  const monthly = transactions.filter((transaction) => inMonth(transaction, year, month))

  return WEEKS.map(({ week, label, firstDay, lastDay }) => {
    const end = Math.min(lastDay, lastDayOfMonth)
    const weekly = monthly.filter((transaction) => {
      const day = dayOf(transaction)
      return day >= firstDay && day <= end
    })
    return {
      week,
      label,
      firstDay,
      lastDay: end,
      hasMovement: weekly.length > 0,
      inCents: sumBy(weekly, isIncome),
      outCents: sumBy(weekly, (transaction) => transaction.type === 'OUT'),
    }
  })
}

export function barHeightPercent(valueCents, maxCents) {
  if (maxCents <= 0) return BAR_MIN_PERCENT
  return Math.max(BAR_MIN_PERCENT, (valueCents / maxCents) * BAR_MAX_PERCENT)
}

export function monthClosing(transactions, initialCents, year, month) {
  const firstDate = `${monthKey(year, month)}-01`
  const before = transactions.filter((transaction) => transaction.date < firstDate)
  const openingCents = computeBalance(before, initialCents)
  const { inCents, outCents } = monthTotals(transactions, year, month)
  return { openingCents, inCents, outCents, closingCents: openingCents + inCents - outCents }
}

export function recentTransactions(transactions, limit = 5) {
  return transactions
    .map((transaction, index) => ({ transaction, index }))
    .sort((a, b) => {
      if (a.transaction.date !== b.transaction.date)
        return a.transaction.date < b.transaction.date ? 1 : -1
      return b.index - a.index
    })
    .slice(0, limit)
    .map(({ transaction }) => transaction)
}
