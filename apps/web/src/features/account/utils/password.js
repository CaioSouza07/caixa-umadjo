export const PASSWORD_MIN_LENGTH = 8

export const PASSWORD_MESSAGES = {
  currentRequired: 'Informe a senha atual.',
  newInvalid: 'A nova senha não atende aos requisitos.',
  confirmRequired: 'Confirme a nova senha.',
  mismatch: 'As senhas não são iguais.',
}

export const PASSWORD_CHANGED_MESSAGE = 'Senha alterada com sucesso.'

const LETTER = /\p{L}/u
const DIGIT = /\p{Nd}/u

export function codePointLength(text) {
  return [...String(text ?? '')].length
}

export function passwordRules(newPassword, currentPassword) {
  const next = String(newPassword ?? '')
  return [
    {
      id: 'length',
      label: 'Pelo menos 8 caracteres',
      met: codePointLength(next) >= PASSWORD_MIN_LENGTH,
    },
    {
      id: 'lettersAndDigits',
      label: 'Letras e números',
      met: LETTER.test(next) && DIGIT.test(next),
    },
    {
      id: 'different',
      label: 'Diferente da senha atual',
      met: next !== '' && next !== String(currentPassword ?? ''),
    },
  ]
}

export function meetsPasswordRules(newPassword, currentPassword) {
  return passwordRules(newPassword, currentPassword).every(({ met }) => met)
}

export function isCurrentPasswordFilled(currentPassword) {
  return [...String(currentPassword ?? '')].some((char) => char > ' ')
}

export function passwordFieldErrors({ currentPassword, newPassword, confirmPassword, attempted }) {
  const errors = {}
  if (attempted && !isCurrentPasswordFilled(currentPassword)) {
    errors.currentPassword = PASSWORD_MESSAGES.currentRequired
  }
  if (attempted && !meetsPasswordRules(newPassword, currentPassword)) {
    errors.newPassword = PASSWORD_MESSAGES.newInvalid
  }
  if (confirmPassword !== '' && confirmPassword !== newPassword) {
    errors.confirmPassword = PASSWORD_MESSAGES.mismatch
  } else if (attempted && confirmPassword === '') {
    errors.confirmPassword = PASSWORD_MESSAGES.confirmRequired
  }
  return errors
}

export function isPasswordFormReady({ currentPassword, newPassword, confirmPassword }) {
  return (
    isCurrentPasswordFilled(currentPassword) &&
    meetsPasswordRules(newPassword, currentPassword) &&
    confirmPassword === newPassword
  )
}
