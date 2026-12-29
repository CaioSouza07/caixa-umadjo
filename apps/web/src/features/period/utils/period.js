import { currentMonth, monthIndex, monthKey, parseMonthKey, shiftMonth } from '../../../lib/date.js'
import { formatMonthShort, formatMonthYearLong } from '../../../lib/format.js'

export const YEARS_BACK = 2

export const ORDER_ERROR = 'O mês inicial precisa vir antes do mês final.'

function keyOf({ year, month }) {
  return monthKey(year, month)
}

function offset(current, months) {
  return keyOf(shiftMonth(current.year, current.month, months))
}

function lastMonths(count) {
  return (current) => ({ from: offset(current, 1 - count), to: keyOf(current) })
}

export const PERIOD_PRESETS = [
  { id: 'this-month', label: 'Este mês', build: lastMonths(1) },
  {
    id: 'last-month',
    label: 'Mês passado',
    build: (current) => ({ from: offset(current, -1), to: offset(current, -1) }),
  },
  { id: 'last-3', label: 'Últimos 3 meses', build: lastMonths(3) },
  { id: 'last-6', label: 'Últimos 6 meses', build: lastMonths(6) },
  { id: 'last-12', label: 'Últimos 12 meses', build: lastMonths(12) },
  {
    id: 'this-year',
    label: 'Este ano',
    build: (current) => ({ from: monthKey(current.year, 1), to: keyOf(current) }),
  },
]

export function defaultPeriod(now = new Date()) {
  const key = keyOf(currentMonth(now))
  return { from: key, to: key }
}

export function samePeriod(a, b) {
  return a.from === b.from && a.to === b.to
}

export function yearOptions(current) {
  return Array.from({ length: YEARS_BACK + 1 }, (_, index) => current.year - index)
}

export function monthsInPeriod({ from, to }) {
  return monthIndex(parseMonthKey(to)) - monthIndex(parseMonthKey(from)) + 1
}

export function formatMonthCount(count) {
  return count === 1 ? '1 mês' : `${count} meses`
}

export function formatPeriod({ from, to }) {
  const start = parseMonthKey(from)
  const end = parseMonthKey(to)
  const startLabel = formatMonthShort(start.year, start.month)
  return from === to ? startLabel : `${startLabel} – ${formatMonthShort(end.year, end.month)}`
}

export function formatPeriodLong({ from, to }) {
  const start = parseMonthKey(from)
  const end = parseMonthKey(to)
  const startLabel = formatMonthYearLong(start.year, start.month)
  return from === to ? startLabel : `${startLabel} a ${formatMonthYearLong(end.year, end.month)}`
}

export function periodSearch({ from, to }) {
  return `?${new URLSearchParams({ de: from, ate: to })}`
}

export function periodMonthKeys({ from, to }) {
  const start = parseMonthKey(from)
  return Array.from({ length: monthsInPeriod({ from, to }) }, (_, index) =>
    keyOf(shiftMonth(start.year, start.month, index)),
  )
}

export function validatePeriod({ from, to }, current = currentMonth()) {
  if (from > to) return ORDER_ERROR
  if (to > keyOf(current)) {
    return `Escolha um período até ${formatMonthYearLong(current.year, current.month)}.`
  }
  return ''
}

export function readPeriod(from, to, current = currentMonth()) {
  if (!parseMonthKey(from) || !parseMonthKey(to)) return null
  if (from < monthKey(current.year - YEARS_BACK, 1)) return null
  if (validatePeriod({ from, to }, current)) return null
  return { from, to }
}
