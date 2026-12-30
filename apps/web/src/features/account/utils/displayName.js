export const NAME_MIN_LENGTH = 2
export const NAME_MAX_LENGTH = 40

export const NAME_MESSAGES = {
  tooShort: 'O nome precisa ter pelo menos 2 letras.',
  tooLong: 'O nome pode ter no máximo 40 caracteres.',
}

const SPACES = /[\t\n\v\f\r\p{Z}]+/gu

function isEdgeSpace(char) {
  return char === ' ' || (char >= '\u001C' && char <= '\u001F')
}

function strip(text) {
  let start = 0
  let end = text.length
  while (start < end && isEdgeSpace(text[start])) start += 1
  while (end > start && isEdgeSpace(text[end - 1])) end -= 1
  return text.slice(start, end)
}

export function normalizeDisplayName(text) {
  return strip(String(text ?? '').replace(SPACES, ' '))
}

export function isNameChanged(text, currentName) {
  return normalizeDisplayName(text) !== normalizeDisplayName(currentName)
}

export function nameUpdatedMessage(name) {
  return `Nome atualizado para ${name}.`
}
