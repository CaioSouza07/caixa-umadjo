import { useCallback, useMemo, useState } from 'react'
import { useLocation, useNavigate } from 'react-router'
import AddFiadoModal from '../components/AddFiadoModal.jsx'
import NewCanteenModal from '../components/NewCanteenModal.jsx'
import { FOCUS_MAIN_STATE, savedCanteenPath } from '../utils/canteenRoutes.js'
import { CanteenDialogsContext } from './CanteenDialogsContext.js'

export default function CanteenDialogsProvider({ children }) {
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const [dialog, setDialog] = useState(null)
  const [currentCanteen, setCurrentCanteen] = useState(null)
  const [shownYear, setShownYear] = useState(null)

  if (dialog && dialog.pathname !== pathname) setDialog(null)

  const openNewCanteen = useCallback(() => setDialog({ kind: 'canteen', pathname }), [pathname])
  const openAddFiado = useCallback(
    (canteen) => setDialog({ kind: 'fiado', canteen, pathname }),
    [pathname],
  )
  const close = useCallback(() => setDialog(null), [])
  const onCanteenSaved = useCallback(
    (canteen) => {
      const path = savedCanteenPath(canteen, shownYear)
      if (path) navigate(path, { state: FOCUS_MAIN_STATE })
      else setDialog(null)
    },
    [navigate, shownYear],
  )

  const value = useMemo(
    () => ({ openNewCanteen, openAddFiado, currentCanteen, setCurrentCanteen, setShownYear }),
    [openNewCanteen, openAddFiado, currentCanteen],
  )

  return (
    <CanteenDialogsContext value={value}>
      {children}
      {dialog?.kind === 'canteen' && <NewCanteenModal onClose={close} onSaved={onCanteenSaved} />}
      {dialog?.kind === 'fiado' && <AddFiadoModal canteen={dialog.canteen} onClose={close} />}
    </CanteenDialogsContext>
  )
}
