import { z } from 'zod'
import { todayISO } from '../../../lib/date.js'
import { parseDecimalBR } from '../../../lib/format.js'

export const RECEIPT_TYPES = ['application/pdf', 'image/jpeg', 'image/png']

const AMOUNT_MESSAGE = 'Informe um valor maior que zero, por exemplo 25,00.'
const DATE_MESSAGE = 'Informe a data do lançamento.'

export const transactionSchema = z.object({
  type: z.enum(['IN', 'OUT']),
  amount: z
    .string()
    .refine((value) => (parseDecimalBR(value) ?? 0) > 0, AMOUNT_MESSAGE)
    .transform((value) => parseDecimalBR(value)),
  description: z.string().trim().min(1, 'Informe a descrição do lançamento.'),
  date: z
    .string()
    .regex(/^\d{4}-\d{2}-\d{2}$/, DATE_MESSAGE)
    .refine((value) => value <= todayISO(), 'A data não pode ser depois de hoje.'),
  receipt: z
    .instanceof(File)
    .refine((file) => RECEIPT_TYPES.includes(file.type), 'Envie um arquivo PDF, JPG ou PNG.')
    .nullable(),
})
