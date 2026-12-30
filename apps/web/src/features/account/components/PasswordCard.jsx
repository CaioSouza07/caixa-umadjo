import { useId } from 'react'
import Alert from '../../../components/ui/Alert.jsx'
import Button from '../../../components/ui/Button.jsx'
import TextField from '../../../components/ui/TextField.jsx'
import { useAuth } from '../../auth/hooks/useAuth.js'
import { usePasswordForm } from '../hooks/usePasswordForm.js'
import PasswordRules from './PasswordRules.jsx'

export default function PasswordCard() {
  const { user } = useAuth()
  const titleId = useId()
  const rulesId = useId()
  const {
    values,
    errors,
    rules,
    ready,
    visible,
    toggleVisible,
    formError,
    submitting,
    refs,
    onChange,
    onKeyDown,
    submit,
  } = usePasswordForm()
  const { currentRef, newRef, confirmRef, buttonRef } = refs
  const type = visible ? 'text' : 'password'

  return (
    <section aria-labelledby={titleId} className="flex flex-col gap-5 rounded-panel bg-card p-4 desktop:p-5">
      <div className="flex items-center justify-between gap-3">
        <h2 id={titleId} className="m-0 text-xl leading-7 font-semibold">
          Alterar senha
        </h2>
        <button
          type="button"
          aria-pressed={visible}
          onClick={toggleVisible}
          className="h-11 shrink-0 rounded-full px-3.5 text-[13px] font-semibold text-ink hover:bg-chip desktop:h-9"
        >
          {visible ? 'Ocultar' : 'Mostrar'}
          <span className="sr-only"> senhas</span>
        </button>
      </div>
      <form onSubmit={submit} onKeyDown={onKeyDown} noValidate className="flex flex-col gap-4">
        <Alert>{formError}</Alert>
        <input type="email" name="username" autoComplete="username" value={user?.email ?? ''} readOnly hidden />
        <TextField
          ref={currentRef}
          label="Senha atual"
          type={type}
          autoComplete="current-password"
          value={values.currentPassword}
          onChange={onChange('currentPassword')}
          error={errors.currentPassword}
          readOnly={submitting}
        />
        <div className="flex flex-col gap-2">
          <TextField
            ref={newRef}
            label="Nova senha"
            type={type}
            autoComplete="new-password"
            value={values.newPassword}
            onChange={onChange('newPassword')}
            error={errors.newPassword}
            describedBy={rulesId}
            readOnly={submitting}
          />
          <PasswordRules id={rulesId} rules={rules} />
        </div>
        <TextField
          ref={confirmRef}
          label="Confirmar nova senha"
          type={type}
          autoComplete="new-password"
          value={values.confirmPassword}
          onChange={onChange('confirmPassword')}
          error={errors.confirmPassword}
          readOnly={submitting}
        />
        <Button
          ref={buttonRef}
          type="submit"
          disabled={!ready}
          loading={submitting}
          keepFocusWhileLoading
          className="desktop:self-start"
        >
          {submitting ? 'Alterando…' : 'Alterar senha'}
        </Button>
      </form>
    </section>
  )
}
