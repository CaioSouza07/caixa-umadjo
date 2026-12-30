import { useEffect, useRef, useState } from 'react'
import { useToast } from '../../../components/ui/toast/useToast.js'
import { changePassword } from '../api/accountApi.js'
import { mapAccountApiError, PASSWORD_FIELDS } from '../utils/accountErrors.js'
import {
  isPasswordFormReady,
  PASSWORD_CHANGED_MESSAGE,
  passwordFieldErrors,
  passwordRules,
} from '../utils/password.js'

const EMPTY = { currentPassword: '', newPassword: '', confirmPassword: '' }
const FIELD_ORDER = ['currentPassword', 'newPassword', 'confirmPassword']

export function usePasswordForm() {
  const { show } = useToast()
  const [values, setValues] = useState(EMPTY)
  const [visible, setVisible] = useState(false)
  const [attempted, setAttempted] = useState(false)
  const [apiErrors, setApiErrors] = useState({})
  const [formError, setFormError] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const inFlight = useRef(false)
  const pendingFocus = useRef(null)
  const currentRef = useRef(null)
  const newRef = useRef(null)
  const confirmRef = useRef(null)
  const buttonRef = useRef(null)

  const localErrors = passwordFieldErrors({ ...values, attempted })
  const errors = {
    currentPassword: localErrors.currentPassword ?? apiErrors.currentPassword,
    newPassword: localErrors.newPassword ?? apiErrors.newPassword,
    confirmPassword: localErrors.confirmPassword,
  }
  const rules = passwordRules(values.newPassword, values.currentPassword)
  const ready = isPasswordFormReady(values)

  useEffect(() => {
    if (submitting || !pendingFocus.current) return
    const target = pendingFocus.current
    pendingFocus.current = null
    const refs = { currentPassword: currentRef, newPassword: newRef }
    if (target !== 'success') {
      refs[target]?.current?.focus()
      return
    }
    const active = document.activeElement
    if (active === document.body || active === buttonRef.current) currentRef.current?.focus()
  }, [submitting])

  const onChange = (field) => (event) => {
    const { value } = event.target
    setValues((current) => ({ ...current, [field]: value }))
    setApiErrors((current) => (current[field] ? { ...current, [field]: undefined } : current))
    setFormError('')
  }

  const submit = async (event) => {
    event?.preventDefault()
    if (inFlight.current) return
    if (!ready) {
      setAttempted(true)
      const next = passwordFieldErrors({ ...values, attempted: true })
      const refs = { currentPassword: currentRef, newPassword: newRef, confirmPassword: confirmRef }
      const first = FIELD_ORDER.find((field) => next[field])
      if (first) refs[first].current?.focus()
      return
    }

    inFlight.current = true
    setSubmitting(true)
    setFormError('')
    try {
      await changePassword({
        currentPassword: values.currentPassword,
        newPassword: values.newPassword,
      })
      setValues(EMPTY)
      setVisible(false)
      setAttempted(false)
      setApiErrors({})
      pendingFocus.current = 'success'
      show({ message: PASSWORD_CHANGED_MESSAGE, variant: 'success' })
    } catch (requestError) {
      const { fieldErrors, firstField, formError: message } = mapAccountApiError(
        requestError,
        PASSWORD_FIELDS,
      )
      setApiErrors(fieldErrors)
      setFormError(message)
      if (firstField) pendingFocus.current = firstField
    } finally {
      inFlight.current = false
      setSubmitting(false)
    }
  }

  const onKeyDown = (event) => {
    if (event.key !== 'Enter' || event.nativeEvent.isComposing) return
    if (event.target.tagName !== 'INPUT') return
    event.preventDefault()
    submit()
  }

  return {
    values,
    errors,
    rules,
    ready,
    visible,
    toggleVisible: () => setVisible((current) => !current),
    formError,
    submitting,
    refs: { currentRef, newRef, confirmRef, buttonRef },
    onChange,
    onKeyDown,
    submit,
  }
}
