import { useEffect, useRef, useState } from 'react'
import { useToast } from '../../../components/ui/toast/useToast.js'
import { todayISO } from '../../../lib/date.js'
import { canteenSavedMessage, sumDrafts } from '../utils/canteen.js'
import {
  canteenRequest,
  DEFAULT_EVENT_NAME,
  mapCanteenApiError,
  MESSAGES,
  parseReceived,
  validateCanteen,
} from '../utils/canteenForm.js'
import { useCanteenActions } from './useCanteenActions.js'
import { useFiadoFieldsState } from './useFiadoFieldsState.js'

export function useNewCanteenForm({ onSaved }) {
  const { createCanteen } = useCanteenActions()
  const { show } = useToast()
  const today = todayISO()
  const [fields, setFields] = useState({ name: DEFAULT_EVENT_NAME, date: today, received: '' })
  const [drafts, setDrafts] = useState([])
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const inFlight = useRef(false)
  const nextKey = useRef(0)
  const pendingFocus = useRef(null)
  const pendingErrorFocus = useRef(null)
  const draftsRef = useRef(null)
  const refs = {
    name: useRef(null),
    date: useRef(null),
    received: useRef(null),
    addButton: useRef(null),
  }

  const clearErrors = (...names) => {
    setFormError('')
    setErrors((current) => {
      if (!names.some((name) => current[name])) return current
      const next = { ...current }
      names.forEach((name) => delete next[name])
      return next
    })
  }

  const fiado = useFiadoFieldsState({ onEdit: () => clearErrors('pendingFiado') })

  useEffect(() => {
    const target = pendingFocus.current
    if (target == null) return
    pendingFocus.current = null
    if (target === 'fiadoName') {
      fiado.refs.debtorName.current?.focus()
      return
    }
    const buttons = draftsRef.current?.querySelectorAll('[data-remove-draft]') ?? []
    const button = buttons[Math.min(target, buttons.length - 1)]
    if (button) button.focus()
    else fiado.refs.debtorName.current?.focus()
  }, [drafts, fiado.refs.debtorName])

  const setField = (name, value) => {
    setFields((current) => ({ ...current, [name]: value }))
    clearErrors(name)
  }

  const addDraft = () => {
    if (inFlight.current) return
    const valid = fiado.validate()
    if (!valid) return
    nextKey.current += 1
    setDrafts((current) => [...current, { ...valid, key: nextKey.current, error: '' }])
    fiado.reset()
    clearErrors('pendingFiado')
    if (errors.received === MESSAGES.receivedOrFiados) clearErrors('received')
    pendingFocus.current = 'fiadoName'
  }

  const removeDraft = (key) => {
    if (inFlight.current) return
    const index = drafts.findIndex((draft) => draft.key === key)
    setDrafts((current) => current.filter((draft) => draft.key !== key))
    setFormError('')
    pendingFocus.current = index
  }

  const focusField = (field) => {
    if (field === 'pendingFiado') refs.addButton.current?.focus()
    else refs[field]?.current?.focus()
  }

  useEffect(() => {
    if (submitting || !pendingErrorFocus.current) return
    const target = pendingErrorFocus.current
    pendingErrorFocus.current = null
    if (target.field) focusField(target.field)
    else draftsRef.current?.querySelectorAll('[data-remove-draft]')[target.draftIndex]?.focus()
  })

  const showApiError = (error) => {
    const { fieldErrors, draftErrors, formError: message } = mapCanteenApiError(error)
    setErrors(Object.fromEntries(fieldErrors.map(({ field, message: text }) => [field, text])))
    setDrafts((current) =>
      current.map((draft, index) => ({
        ...draft,
        error: draftErrors.find((item) => item.index === index)?.message ?? '',
      })),
    )
    setFormError(message)
    if (fieldErrors.length > 0) pendingErrorFocus.current = { field: fieldErrors[0].field }
    else if (draftErrors.length > 0) pendingErrorFocus.current = { draftIndex: draftErrors[0].index }
  }

  const submit = async (event) => {
    event?.preventDefault()
    if (inFlight.current) return
    const failure = validateCanteen({ ...fields, drafts, pendingFiado: fiado.values, today: todayISO() })
    if (failure) {
      setFormError('')
      setErrors({ [failure.field]: failure.message })
      focusField(failure.field)
      return
    }

    inFlight.current = true
    setSubmitting(true)
    setFormError('')
    setErrors({})
    const request = canteenRequest({ ...fields, drafts })
    let created
    try {
      created = await createCanteen(request)
    } catch (error) {
      inFlight.current = false
      setSubmitting(false)
      showApiError(error)
      return
    }
    onSaved(created)
    show({ message: canteenSavedMessage(request.receivedCents, request.fiados.length), variant: 'success' })
  }

  const receivedCents = parseReceived(fields.received).cents
  const fiadosCents = sumDrafts(drafts)

  return {
    today,
    fields,
    setField,
    drafts,
    draftsRef,
    addDraft,
    removeDraft,
    fiado,
    errors,
    formError,
    refs,
    submitting,
    submit,
    totals: { receivedCents, fiadosCents, totalCents: receivedCents + fiadosCents },
  }
}
