import { CircleHelp } from 'lucide-react'
import { useState } from 'react'
import Button from './Button.jsx'
import Modal from './Modal.jsx'

export default function InfoButton({ title, paragraphs, className = '' }) {
  const [open, setOpen] = useState(false)
  const close = () => setOpen(false)

  return (
    <>
      <button
        type="button"
        aria-haspopup="dialog"
        aria-label={`Ajuda: ${title}`}
        title={title}
        onClick={() => setOpen(true)}
        className={`inline-flex size-8 shrink-0 items-center justify-center rounded-full text-ink-muted hover:bg-chip hover:text-ink max-desktop:size-11 ${className}`}
      >
        <CircleHelp size={18} aria-hidden="true" />
      </button>
      {open && (
        <Modal
          title={title}
          onClose={close}
          size="sm"
          closeButton={false}
          footer={
            <Button size="lg" fullWidth onClick={close} data-autofocus>
              Entendi
            </Button>
          }
        >
          <div className="flex flex-col gap-2.5 text-sm leading-[21px] text-ink">
            {paragraphs.map((paragraph) => (
              <p key={paragraph} className="m-0">
                {paragraph}
              </p>
            ))}
          </div>
        </Modal>
      )}
    </>
  )
}
