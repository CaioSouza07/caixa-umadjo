export const BAR_MAX_PERCENT = 80
export const BAR_MIN_PERCENT = 2

export function isIncome(transaction) {
  return transaction.type === 'IN' || transaction.type === 'CANTINA'
}

export function signedAmount(transaction) {
  return isIncome(transaction) ? transaction.amountCents : -transaction.amountCents
}

export function barHeightPercent(valueCents, maxCents) {
  if (maxCents <= 0) return BAR_MIN_PERCENT
  return Math.max(BAR_MIN_PERCENT, (valueCents / maxCents) * BAR_MAX_PERCENT)
}

export function toWeeks(weeks = []) {
  return weeks.map(({ week, startDay, endDay, inCents, outCents }) => ({
    week,
    label: `Semana ${week}`,
    firstDay: startDay,
    lastDay: endDay,
    hasMovement: inCents > 0 || outCents > 0,
    inCents,
    outCents,
  }))
}

export function toClosing({ period }) {
  return {
    openingCents: period.openingBalanceCents,
    inCents: period.inCents,
    outCents: period.outCents,
    closingCents: period.closingBalanceCents,
  }
}

export function toDashboardSummary(summary) {
  const { currentBalanceCents, period, weeks } = summary
  return {
    balanceCents: currentBalanceCents,
    totals: {
      inCents: period.inCents,
      outCents: period.outCents,
      cantinaCents: period.cantinaCents,
    },
    weeks: toWeeks(weeks),
    closing: toClosing(summary),
  }
}
