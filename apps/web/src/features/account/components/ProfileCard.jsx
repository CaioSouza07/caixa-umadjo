import Alert from '../../../components/ui/Alert.jsx'
import Avatar from '../../../components/ui/Avatar.jsx'
import Button from '../../../components/ui/Button.jsx'
import TextField from '../../../components/ui/TextField.jsx'
import { initials } from '../../../lib/format.js'
import { roleLabel } from '../../auth/utils/roles.js'
import { useProfileForm } from '../hooks/useProfileForm.js'
import { NAME_MAX_LENGTH } from '../utils/displayName.js'

export default function ProfileCard() {
  const { user, name, error, formError, submitting, changed, inputRef, buttonRef, onChange, submit } =
    useProfileForm()

  return (
    <section aria-label="Perfil" className="flex flex-col gap-5 rounded-panel bg-card p-4 desktop:p-5">
      <div className="flex min-w-0 items-center gap-4">
        <Avatar size="lg" initials={initials(user?.name)} />
        <div className="flex min-w-0 flex-col gap-0.5">
          <h2 className="m-0 text-xl leading-7 font-semibold wrap-anywhere">{user?.name}</h2>
          <p className="m-0 text-[13px] text-ink-muted wrap-anywhere">
            {roleLabel(user?.role)} · {user?.email}
          </p>
        </div>
      </div>
      <form onSubmit={submit} noValidate className="flex flex-col gap-4">
        <Alert>{formError}</Alert>
        <TextField
          ref={inputRef}
          label="Nome de exibição"
          hint="Aparece no topo do app."
          error={error}
          value={name}
          onChange={onChange}
          maxLength={NAME_MAX_LENGTH}
          autoComplete="name"
          readOnly={submitting}
        />
        <Button
          ref={buttonRef}
          type="submit"
          disabled={!changed}
          loading={submitting}
          keepFocusWhileLoading
          className="desktop:self-start"
        >
          {submitting ? 'Salvando…' : 'Salvar nome'}
        </Button>
      </form>
    </section>
  )
}
