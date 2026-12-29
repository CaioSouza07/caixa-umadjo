import { useEffect, useRef, useState } from 'react'
import { useToast } from '../../../components/ui/toast/useToast.js'
import { fiadoAddedMessage } from '../utils/canteen.js'
import { mapFiadoApiError } from '../utils/canteenForm.js'
import { useCanteenActions } from './useCanteenActions.js'
import { useFiadoFieldsState } from './useFiadoFieldsState.js'

export function useAddFiadoForm({ canteen, onSaved }) {
  const { addFiado } = useCanteenActions()
  const { show } = useToast()
  const [formError, setFormError] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const inFlight = useRef(false)
  const pendingFocus = useRef(null)
  const fiado = useFiadoFieldsState({ onEdit: () => setFormError('') })
  const { focusFirstError } = fiado

  useEffect(() => {
    if (submitting || !pendingFocus.current) return
    const next = pendingFocus.current
    pendingFocus.current = null
    focusFirstError(next)
  }, [submitting, focusFirstError])

  const submit = async (event) => {
    event?.preventDefault()
    if (inFlight.current) return
    const valid = fiado.validate()
    if (!valid) return

    inFlight.current = true
    setSubmitting(true)
    setFormError('')
    let created
    try {
      created = await addFiado(canteen.id, valid)
    } catch (error) {
      inFlight.current = false
      setSubmitting(false)
      const { fieldErrors, formError: message } = mapFiadoApiError(error)
      setFormError(message)
      if (fieldErrors.length > 0) {
        const next = Object.fromEntries(fieldErrors.map(({ field, message: text }) => [field, text]))
        fiado.setErrors(next)
        pendingFocus.current = next
      }
      return
    }
    onSaved()
    show({ message: fiadoAddedMessage(created.amountCents, created.debtorName), variant: 'success' })
  }

  return { fiado, formError, submitting, submit }
}
