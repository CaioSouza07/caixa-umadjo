const pad = (value) => String(value).padStart(2, '0')

const APP_TIME_ZONE = 'America/Sao_Paulo'

const appDateFormatter = new Intl.DateTimeFormat('en-CA', {
  timeZone: APP_TIME_ZONE,
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
})

function appDateParts(date) {
  const parts = Object.fromEntries(
    appDateFormatter.formatToParts(date).map(({ type, value }) => [type, value]),
  )
  return { year: parts.year, month: parts.month, day: parts.day }
}

export function todayISO(now = new Date()) {
  const { year, month, day } = appDateParts(now)
  return `${year}-${month}-${day}`
}

export function appDateISO(instant) {
  return todayISO(new Date(instant))
}

export function currentMonth(now = new Date()) {
  const { year, month } = appDateParts(now)
  return { year: Number(year), month: Number(month) }
}

export function monthKey(year, month) {
  return `${year}-${pad(month)}`
}

export function shiftMonth(year, month, offset) {
  const date = new Date(year, month - 1 + offset, 1)
  return { year: date.getFullYear(), month: date.getMonth() + 1 }
}

const MONTH_KEY = /^(\d{4})-(0[1-9]|1[0-2])$/

export function parseMonthKey(key) {
  const match = MONTH_KEY.exec(String(key ?? ''))
  if (!match) return null
  return { year: Number(match[1]), month: Number(match[2]) }
}

export function monthIndex({ year, month }) {
  return year * 12 + (month - 1)
}
