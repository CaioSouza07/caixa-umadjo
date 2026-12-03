import { daysInMonth, monthKey, shiftMonth } from '../../../lib/date.js'

export const INITIAL_BALANCE_CENTS = 35000

const CURRENT_MONTH = [
  {
    day: 2,
    description: 'Oferta do culto de jovens',
    type: 'IN',
    amountCents: 42000,
    hasReceipt: false,
  },
  {
    day: 4,
    description: 'Compra de refrigerantes',
    type: 'OUT',
    amountCents: 8650,
    hasReceipt: true,
  },
  {
    day: 7,
    description: 'Cantina — Congresso de jovens',
    type: 'CANTINA',
    amountCents: 31500,
    hasReceipt: false,
  },
  {
    day: 10,
    description: 'Aluguel de som para o ensaio',
    type: 'OUT',
    amountCents: 15000,
    hasReceipt: true,
  },
  {
    day: 13,
    description: 'Inscrições do Congresso',
    type: 'IN',
    amountCents: 60000,
    hasReceipt: false,
  },
  {
    day: 17,
    description: 'Material para decoração',
    type: 'OUT',
    amountCents: 12390,
    hasReceipt: true,
  },
  {
    day: 20,
    description: 'Oferta do culto de jovens',
    type: 'IN',
    amountCents: 38550,
    hasReceipt: false,
  },
]

const PREVIOUS_MONTH = [
  {
    day: 3,
    description: 'Oferta do culto de jovens',
    type: 'IN',
    amountCents: 39000,
    hasReceipt: false,
  },
  {
    day: 8,
    description: 'Compra de refrigerantes',
    type: 'OUT',
    amountCents: 7480,
    hasReceipt: true,
  },
  {
    day: 12,
    description: 'Aluguel de som para o ensaio',
    type: 'OUT',
    amountCents: 15000,
    hasReceipt: true,
  },
  {
    day: 18,
    description: 'Inscrições do Congresso',
    type: 'IN',
    amountCents: 24000,
    hasReceipt: false,
  },
  {
    day: 24,
    description: 'Material para decoração',
    type: 'OUT',
    amountCents: 9320,
    hasReceipt: false,
  },
  {
    day: 27,
    description: 'Compra de refrigerantes',
    type: 'OUT',
    amountCents: 6150,
    hasReceipt: true,
  },
]

const PREVIOUS_MONTHS = 12
const WEEKS_WITH_MOVEMENT_END = 21

function variation(monthOffset, index) {
  return ((monthOffset * 7 + index * 3) % 9) * 150
}

function previousMonthEntries(year, month, monthOffset) {
  const count = monthOffset % 2 === 0 ? 6 : 5
  const lastDay = daysInMonth(year, month)
  return PREVIOUS_MONTH.slice(0, count).map((entry, index) => ({
    ...entry,
    day: Math.min(entry.day, lastDay),
    amountCents: entry.amountCents + variation(monthOffset, index),
  }))
}

function currentMonthEntries(today) {
  const limit = Math.min(today.getDate(), WEEKS_WITH_MOVEMENT_END)
  return CURRENT_MONTH.map((entry) => ({
    ...entry,
    day: Math.max(1, Math.round((entry.day * limit) / WEEKS_WITH_MOVEMENT_END)),
  }))
}

function toTransactions(year, month, entries) {
  const key = monthKey(year, month)
  return entries.map(({ day, ...entry }, index) => ({
    id: `mock-${key}-${index + 1}`,
    date: `${key}-${String(day).padStart(2, '0')}`,
    ...entry,
  }))
}

export function createMockTransactions(today = new Date()) {
  const year = today.getFullYear()
  const month = today.getMonth() + 1
  const transactions = []

  for (let offset = PREVIOUS_MONTHS; offset >= 1; offset -= 1) {
    const target = shiftMonth(year, month, -offset)
    transactions.push(
      ...toTransactions(
        target.year,
        target.month,
        previousMonthEntries(target.year, target.month, offset),
      ),
    )
  }

  transactions.push(...toTransactions(year, month, currentMonthEntries(today)))
  return transactions
}
