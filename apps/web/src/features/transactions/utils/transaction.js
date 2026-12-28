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
