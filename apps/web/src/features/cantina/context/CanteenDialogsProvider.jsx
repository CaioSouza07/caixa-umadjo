import { useCallback, useMemo, useState } from 'react'
import { useLocation } from 'react-router'
import AddFiadoModal from '../components/AddFiadoModal.jsx'
import NewCanteenModal from '../components/NewCanteenModal.jsx'
import { CanteenDialogsContext } from './CanteenDialogsContext.js'

export default function CanteenDialogsProvider({ children }) {
  const { pathname } = useLocation()
  const [dialog, setDialog] = useState(null)
  const [currentCanteen, setCurrentCanteen] = useState(null)

  if (dialog && dialog.pathname !== pathname) setDialog(null)

  const openNewCanteen = useCallback(() => setDialog({ kind: 'canteen', pathname }), [pathname])
  const openAddFiado = useCallback(
    (canteen) => setDialog({ kind: 'fiado', canteen, pathname }),
    [pathname],
  )
  const close = useCallback(() => setDialog(null), [])

  const value = useMemo(
    () => ({ openNewCanteen, openAddFiado, currentCanteen, setCurrentCanteen }),
    [openNewCanteen, openAddFiado, currentCanteen],
  )

  return (
    <CanteenDialogsContext value={value}>
      {children}
      {dialog?.kind === 'canteen' && <NewCanteenModal onClose={close} />}
      {dialog?.kind === 'fiado' && <AddFiadoModal canteen={dialog.canteen} onClose={close} />}
    </CanteenDialogsContext>
  )
}
