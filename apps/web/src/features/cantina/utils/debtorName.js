import { formatBRL } from '../../../lib/format.js'

const SPACES = /[\t\n\v\f\r\p{Z}]+/gu
const MARKS = /\p{M}+/gu

export function normalizeName(text) {
  return String(text ?? '')
    .replace(SPACES, ' ')
    .trim()
}

export function nameKey(text) {
  const lower = normalizeName(text).toLowerCase().normalize('NFD').replace(MARKS, '')
  return normalizeName(lower.normalize('NFC'))
}

export function findSameName(name, people) {
  const key = nameKey(name)
  if (!key) return null
  return people.find((person) => nameKey(person.name) === key) ?? null
}

export function nameStatus(name, suggestions) {
  if (!nameKey(name)) return null
  const match = findSameName(name, suggestions)
  if (match && match.openCents > 0) {
    return {
      kind: 'owes',
      text: `${match.name} já deve ${formatBRL(match.openCents)}. Vai somar na conta dessa pessoa.`,
    }
  }
  if (match) return { kind: 'listed', text: `${match.name} já está nesta lista.` }
  if (suggestions.length > 0) {
    return {
      kind: 'pick',
      text: 'Se for alguém da lista, toque no nome acima. Se não, continue: será um nome novo.',
    }
  }
  return { kind: 'new', text: 'Nome novo na lista de fiados.' }
}

export function suggestionsTitle(name) {
  return normalizeName(name) ? 'Devendo, com esse nome' : 'Quem está devendo'
}

export function suggestionNote(person) {
  return person.openCents > 0 ? `deve ${formatBRL(person.openCents)}` : 'sem dívida'
}
