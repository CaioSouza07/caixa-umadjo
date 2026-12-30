import { useEffect, useRef, useState } from 'react'
import { useToast } from '../../../components/ui/toast/useToast.js'
import { useAuth } from '../../auth/hooks/useAuth.js'
import { updateProfile } from '../api/accountApi.js'
import { validateProfile } from '../schemas/profileSchema.js'
import { mapAccountApiError, PROFILE_FIELDS } from '../utils/accountErrors.js'
import { isNameChanged, nameUpdatedMessage } from '../utils/displayName.js'

export function useProfileForm() {
  const { user, updateUser } = useAuth()
  const { show } = useToast()
  const [name, setName] = useState(user?.name ?? '')
  const [error, setError] = useState('')
  const [formError, setFormError] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const inFlight = useRef(false)
  const pendingFocus = useRef(null)
  const inputRef = useRef(null)
  const buttonRef = useRef(null)

  const changed = isNameChanged(name, user?.name)

  useEffect(() => {
    if (submitting || !pendingFocus.current) return
    const target = pendingFocus.current
    pendingFocus.current = null
    const active = document.activeElement
    if (target === 'error' || active === document.body || active === buttonRef.current) {
      inputRef.current?.focus()
    }
  }, [submitting])

  const onChange = (event) => {
    setName(event.target.value)
    setError('')
    setFormError('')
  }

  const submit = async (event) => {
    event?.preventDefault()
    if (inFlight.current || !changed) return
    const { data, errors } = validateProfile({ name })
    if (!data) {
      setError(errors.name ?? '')
      inputRef.current?.focus()
      return
    }

    inFlight.current = true
    setSubmitting(true)
    setError('')
    setFormError('')
    try {
      const updated = await updateProfile(data)
      updateUser(updated)
      setName(updated.name)
      pendingFocus.current = 'success'
      show({ message: nameUpdatedMessage(updated.name), variant: 'success' })
    } catch (requestError) {
      const { fieldErrors, firstField, formError: message } = mapAccountApiError(
        requestError,
        PROFILE_FIELDS,
      )
      setError(fieldErrors.name ?? '')
      setFormError(message)
      if (firstField) pendingFocus.current = 'error'
    } finally {
      inFlight.current = false
      setSubmitting(false)
    }
  }

  return { user, name, error, formError, submitting, changed, inputRef, buttonRef, onChange, submit }
}
