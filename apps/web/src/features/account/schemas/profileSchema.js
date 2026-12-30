import { z } from 'zod'
import {
  NAME_MAX_LENGTH,
  NAME_MESSAGES,
  NAME_MIN_LENGTH,
  normalizeDisplayName,
} from '../utils/displayName.js'

export const profileSchema = z.object({
  name: z
    .string()
    .transform(normalizeDisplayName)
    .pipe(
      z
        .string()
        .refine((name) => name.length >= NAME_MIN_LENGTH, { message: NAME_MESSAGES.tooShort, abort: true })
        .refine((name) => name.length <= NAME_MAX_LENGTH, { message: NAME_MESSAGES.tooLong }),
    ),
})

export function validateProfile(values) {
  const result = profileSchema.safeParse(values)
  if (result.success) return { data: result.data, errors: {} }
  const errors = {}
  result.error.issues.forEach(({ path, message }) => {
    const field = path[0]
    if (field && !errors[field]) errors[field] = message
  })
  return { data: null, errors }
}
