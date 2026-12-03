import { useState } from 'react'
import { createMockFiados } from '../mocks/fiados.js'

export function useFiados() {
  const [fiados] = useState(createMockFiados)
  return fiados
}
