import Alert from '../../../components/ui/Alert.jsx'
import Button from '../../../components/ui/Button.jsx'
import Modal from '../../../components/ui/Modal.jsx'
import { useAddFiadoForm } from '../hooks/useAddFiadoForm.js'
import { canteenEventLine } from '../utils/canteen.js'
import FiadoFields from './FiadoFields.jsx'

const FORM_ID = 'add-fiado-form'

export default function AddFiadoModal({ canteen, onClose }) {
  const { fiado, formError, submitting, submit } = useAddFiadoForm({ canteen, onSaved: onClose })

  return (
    <Modal
      title="Adicionar fiado"
      subtitle={canteenEventLine(canteen.name, canteen.date)}
      onClose={onClose}
      dismissible={!submitting}
      footer={
        <div className="grid grid-cols-[1fr_2fr] gap-2 desktop:flex desktop:justify-end">
          <Button variant="secondary" size="lg" onClick={onClose} disabled={submitting}>
            Cancelar
          </Button>
          <Button type="submit" form={FORM_ID} size="lg" loading={submitting} keepFocusWhileLoading>
            {submitting ? 'Salvando…' : 'Salvar fiado'}
          </Button>
        </div>
      }
    >
      <form id={FORM_ID} onSubmit={submit} noValidate className="flex flex-col gap-4">
        <Alert>{formError}</Alert>
        <FiadoFields
          values={fiado.values}
          errors={fiado.errors}
          refs={fiado.refs}
          onChange={fiado.onChange}
          disabled={submitting}
          autoFocus
        />
      </form>
    </Modal>
  )
}
