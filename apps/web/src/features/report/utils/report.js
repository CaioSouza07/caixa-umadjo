import { parseMonthKey } from '../../../lib/date.js'
import { formatDateBR, formatMonthLong } from '../../../lib/format.js'
import { formatPeriodLong, periodMonthKeys, periodSearch } from '../../period/utils/period.js'
import { isIncome, toClosing } from '../../transactions/utils/summary.js'

export const REPORT_PATH = '/relatorio'

export function reportLink(period) {
  return { pathname: REPORT_PATH, search: periodSearch(period) }
}

export function reportTitle(period) {
  return `Relatório do caixa · ${formatPeriodLong(period)}`
}

export function generatedOnText(isoDate) {
  return `Gerado em ${formatDateBR(isoDate)}`
}

export function formatMonthRowLabel(key) {
  const { year, month } = parseMonthKey(key)
  return `${formatMonthLong(month)} ${year}`
}

export function buildMonthRows(period, openingCents, months = []) {
  const byMonth = new Map(months.map((item) => [item.month, item]))
  let balance = openingCents

  return periodMonthKeys(period).map((key) => {
    const found = byMonth.get(key)
    const inCents = found?.inCents ?? 0
    const outCents = found?.outCents ?? 0
    balance = found ? found.closingBalanceCents : balance + inCents - outCents
    return {
      month: key,
      label: formatMonthRowLabel(key),
      inCents,
      outCents,
      resultCents: inCents - outCents,
      closingCents: balance,
    }
  })
}

export function sumTransactions(transactions) {
  return transactions.reduce(
    (totals, transaction) =>
      isIncome(transaction)
        ? { ...totals, inCents: totals.inCents + transaction.amountCents }
        : { ...totals, outCents: totals.outCents + transaction.amountCents },
    { inCents: 0, outCents: 0 },
  )
}

function compareDesc(a = '', b = '') {
  if (a === b) return 0
  return a < b ? 1 : -1
}

export function sortByDateDesc(transactions) {
  return [...transactions].sort(
    (a, b) => compareDesc(a.date, b.date) || compareDesc(a.createdAt, b.createdAt),
  )
}

export function buildReport(period, summary, transactions) {
  const totals = toClosing(summary)
  return {
    totals,
    months: buildMonthRows(period, totals.openingCents, summary.months),
    transactions: sortByDateDesc(transactions),
  }
}
