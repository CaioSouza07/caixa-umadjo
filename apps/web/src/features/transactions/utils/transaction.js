export const TYPE_LABELS = {
  IN: 'Entrada',
  OUT: 'Saída',
  CANTINA: 'Cantina',
}

export function isEditable(transaction) {
  return transaction.origin === 'MANUAL'
}

export function toTransactionData({ date, description, type, amountCents }) {
  return { date, description, type, amountCents }
}

export function sameTransactionData(a, b) {
  return (
    a.date === b.date &&
    a.description === b.description &&
    a.type === b.type &&
    a.amountCents === b.amountCents
  )
}

export function uniqueById(items) {
  const seen = new Set()
  return items.filter((item) => {
    if (seen.has(item.id)) return false
    seen.add(item.id)
    return true
  })
}

export function singleUseAction(label, run) {
  let used = false
  return {
    label,
    onClick: () => {
      if (used) return
      used = true
      run()
    },
  }
}
