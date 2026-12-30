import { mapApiError } from '../../transactions/utils/formErrors.js'

export const PROFILE_FIELDS = ['name']
export const PASSWORD_FIELDS = ['currentPassword', 'newPassword']

export function mapAccountApiError(error, fields) {
  const fieldMap = Object.fromEntries(fields.map((field) => [field, field]))
  const { fieldErrors, formError } = mapApiError(error, fieldMap)
  const errors = Object.fromEntries(fieldErrors.map(({ field, message }) => [field, message]))
  const firstField = fields.find((field) => errors[field]) ?? null
  return { fieldErrors: errors, firstField, formError }
}
