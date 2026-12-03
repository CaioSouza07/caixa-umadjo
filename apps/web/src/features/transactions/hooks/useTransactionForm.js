import { zodResolver } from '@hookform/resolvers/zod'
import { useForm, useWatch } from 'react-hook-form'
import { useToast } from '../../../components/ui/toast/useToast.js'
import { todayISO } from '../../../lib/date.js'
import { formatBRL } from '../../../lib/format.js'
import { transactionSchema } from '../schemas/transactionSchema.js'
import { useTransactions } from './useTransactions.js'

export function useTransactionForm({ onSaved }) {
  const { addTransaction, removeTransaction } = useTransactions()
  const { show } = useToast()

  const { register, control, handleSubmit, formState } = useForm({
    resolver: zodResolver(transactionSchema),
    defaultValues: { type: 'IN', amount: '', description: '', date: todayISO(), receipt: null },
  })

  const onSubmit = handleSubmit(({ type, amount, description, date, receipt }) => {
    const id = addTransaction({
      date,
      description,
      type,
      amountCents: amount,
      hasReceipt: Boolean(receipt),
    })
    onSaved()
    show({
      message: `${type === 'IN' ? 'Entrada' : 'Saída'} de ${formatBRL(amount)} registrada.`,
      variant: 'success',
      action: {
        label: 'Desfazer',
        onClick: () => {
          removeTransaction(id)
          show({ message: 'Lançamento desfeito.', variant: 'neutral' })
        },
      },
    })
  })

  const type = useWatch({ control, name: 'type' })

  return { register, control, type, today: todayISO(), errors: formState.errors, onSubmit }
}
