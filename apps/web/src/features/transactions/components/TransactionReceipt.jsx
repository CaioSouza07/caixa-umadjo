import { Archive, Download, FileText, Paperclip } from 'lucide-react'
import { useRef } from 'react'
import Button from '../../../components/ui/Button.jsx'
import Skeleton from '../../../components/ui/Skeleton.jsx'
import { useReceiptFile } from '../hooks/useReceiptFile.js'
import { isImageReceipt, RECEIPT_ACCEPT } from '../utils/receipt.js'

function saveFile(url, fileName) {
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  link.rel = 'noopener'
  document.body.append(link)
  link.click()
  link.remove()
}

function Thumbnail({ image, status, url }) {
  const box = 'flex size-14 shrink-0 items-center justify-center overflow-hidden rounded-xl bg-chip'
  if (!image) {
    return (
      <span className={`${box} text-ink-muted`} aria-hidden="true">
        <FileText size={26} />
      </span>
    )
  }
  if (status === 'ready') {
    return (
      <span className={box}>
        <img src={url} alt="" className="size-full object-cover" />
      </span>
    )
  }
  return (
    <span className={box} aria-hidden="true">
      {status === 'loading' ? (
        <Skeleton inline={false} className="size-full" />
      ) : (
        <Paperclip size={22} className="text-ink-muted" />
      )}
    </span>
  )
}

function ReceiptCard({ receipt, ref }) {
  const image = isImageReceipt(receipt.contentType)
  const { status, url, error, load } = useReceiptFile(receipt, { preload: image })

  const view = async () => {
    if (url) {
      window.open(url, '_blank')
      return
    }
    const tab = window.open('', '_blank')
    const loaded = await load()
    if (!loaded) {
      tab?.close()
      return
    }
    if (tab) tab.location.href = loaded
    else window.open(loaded, '_blank')
  }

  const download = async () => {
    const loaded = url ?? (await load())
    if (loaded) saveFile(loaded, receipt.fileName)
  }

  return (
    <div aria-busy={status === 'loading' || undefined} className="flex flex-col gap-1.5">
      <div className="flex items-center gap-2 rounded-field bg-frame p-2">
        <button
          ref={ref}
          type="button"
          onClick={view}
          className="flex min-w-0 flex-1 items-center gap-3 rounded-xl border-0 bg-transparent p-0 text-left text-ink"
        >
          <Thumbnail image={image} status={status} url={url} />
          <span className="flex min-w-0 flex-col">
            <span className="truncate text-[13px] font-semibold">{receipt.fileName}</span>
            <span className="text-xs text-ink-muted">Toque para ver em tela cheia</span>
          </span>
        </button>
        <Button variant="secondary" size="sm" onClick={download} className="shrink-0">
          <Download size={16} aria-hidden="true" />
          Baixar
        </Button>
      </div>
      {status === 'error' && (
        <p role="alert" className="m-0 text-[13px] font-semibold text-danger">
          {error}
        </p>
      )}
    </div>
  )
}

function ArchivedReceipt({ receipt }) {
  return (
    <div className="flex items-center gap-3 rounded-field bg-frame p-3">
      <span
        className="flex size-10 shrink-0 items-center justify-center rounded-xl bg-chip text-ink-muted"
        aria-hidden="true"
      >
        <Archive size={20} />
      </span>
      <span className="flex min-w-0 flex-col">
        <span className="truncate text-[13px] font-semibold">{receipt.fileName}</span>
        <span className="text-xs text-ink-muted">
          Arquivado no backup <strong className="text-ink">{receipt.archivedIn}</strong>.
        </span>
      </span>
    </div>
  )
}

function attachLabel({ preparing, attaching }) {
  if (preparing) return 'Preparando imagem…'
  if (attaching) return 'Enviando comprovante…'
  return 'Anexar comprovante'
}

function AttachReceipt({ attach, disabled }) {
  const inputRef = useRef(null)
  const { preparing, attaching, busy, error, select } = attach

  const pick = () => {
    if (busy || disabled) return
    inputRef.current?.click()
  }

  const handleChange = (event) => {
    const file = event.target.files?.[0] ?? null
    event.target.value = ''
    if (file) select(file)
  }

  return (
    <div className="flex flex-col gap-2">
      <p className="m-0 text-[13px] text-ink-muted">Sem comprovante anexado.</p>
      <input
        ref={inputRef}
        type="file"
        accept={RECEIPT_ACCEPT}
        onChange={handleChange}
        tabIndex={-1}
        aria-hidden="true"
        className="hidden"
      />
      <Button
        variant="secondary"
        size="sm"
        loading={busy}
        keepFocusWhileLoading
        disabled={disabled}
        onClick={pick}
        className="self-start"
      >
        {!busy && <Paperclip size={16} aria-hidden="true" />}
        {attachLabel({ preparing, attaching })}
      </Button>
      {error && (
        <p role="alert" className="m-0 text-[13px] font-semibold text-danger">
          {error}
        </p>
      )}
    </div>
  )
}

export default function TransactionReceipt({ receipt, attach, disabled, cardRef }) {
  let content
  if (!receipt) content = <AttachReceipt attach={attach} disabled={disabled} />
  else if (receipt.archivedIn) content = <ArchivedReceipt receipt={receipt} />
  else content = <ReceiptCard key={receipt.id} receipt={receipt} ref={cardRef} />

  return (
    <section className="flex flex-col gap-1.5">
      <h3 className="m-0 text-sm font-semibold">Comprovante</h3>
      {content}
    </section>
  )
}
