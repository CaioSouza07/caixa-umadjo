const MINUS = '\u2212'

const MONTHS = [
  'Janeiro',
  'Fevereiro',
  'Março',
  'Abril',
  'Maio',
  'Junho',
  'Julho',
  'Agosto',
  'Setembro',
  'Outubro',
  'Novembro',
  'Dezembro',
]

const currency = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })

const compactCurrency = new Intl.NumberFormat('pt-BR', {
  style: 'currency',
  currency: 'BRL',
  minimumFractionDigits: 0,
  maximumFractionDigits: 0,
})

export function formatBRL(cents) {
  const formatted = currency.format(Math.abs(cents) / 100)
  return cents < 0 ? `${MINUS} ${formatted}` : formatted
}

export function formatSignedBRL(cents) {
  return `${cents < 0 ? MINUS : '+'} ${formatBRL(Math.abs(cents))}`
}

export function formatBRLCompact(cents) {
  const formatted = compactCurrency.format(Math.round(Math.abs(cents) / 100))
  return cents < 0 ? `${MINUS} ${formatted}` : formatted
}

const DECIMAL_BR = /^(\d{1,3}(?:\.\d{3})+|\d+)(?:,(\d{1,2}))?$/

export function parseDecimalBR(value) {
  const match = DECIMAL_BR.exec(String(value ?? '').trim())
  if (!match) return null
  const [, integerPart, fractionPart = ''] = match
  const cents = Number(integerPart.replaceAll('.', '')) * 100 + Number(fractionPart.padEnd(2, '0'))
  return Number.isSafeInteger(cents) ? cents : null
}

export function formatDateBR(isoDate) {
  const [year, month, day] = isoDate.split('-')
  return `${day}/${month}/${year}`
}

export function formatDayMonthBR(isoDate) {
  const [, month, day] = isoDate.split('-')
  return `${day}/${month}`
}

export function initials(name) {
  const parts = String(name ?? '')
    .trim()
    .split(/\s+/)
    .filter(Boolean)
  if (parts.length === 0) return ''
  const first = parts[0][0]
  const last = parts.length > 1 ? parts[parts.length - 1][0] : ''
  return `${first}${last}`.toUpperCase()
}

export function formatMonthLong(month) {
  return MONTHS[month - 1]
}

export function formatMonthShort(year, month) {
  return `${MONTHS[month - 1].slice(0, 3)} ${year}`
}

export function formatDecimalBR(cents) {
  const whole = Math.floor(cents / 100)
  const fraction = String(cents % 100).padStart(2, '0')
  return `${whole},${fraction}`
}

export function formatMonthYearLong(year, month) {
  return `${MONTHS[month - 1].toLowerCase()} de ${year}`
}
