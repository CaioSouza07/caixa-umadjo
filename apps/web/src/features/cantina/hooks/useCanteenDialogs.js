import { useContext, useEffect } from 'react'
import { CanteenDialogsContext } from '../context/CanteenDialogsContext.js'

export function useCanteenDialogs() {
  const context = useContext(CanteenDialogsContext)
  if (!context) throw new Error('useCanteenDialogs deve ser usado dentro de CanteenDialogsProvider')
  return context
}

export function useCurrentCanteen(canteen) {
  const { setCurrentCanteen } = useCanteenDialogs()

  useEffect(() => {
    setCurrentCanteen(canteen)
    return () => setCurrentCanteen(null)
  }, [canteen, setCurrentCanteen])
}

export function useShownCanteenYear(year) {
  const { setShownYear } = useCanteenDialogs()

  useEffect(() => {
    setShownYear(year)
    return () => setShownYear(null)
  }, [year, setShownYear])
}
