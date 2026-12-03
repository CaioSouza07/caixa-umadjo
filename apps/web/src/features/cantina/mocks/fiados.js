import { shiftMonth } from '../../../lib/date.js'

export function createMockFiados(today = new Date()) {
  const current = { year: today.getFullYear(), month: today.getMonth() + 1 }
  const previous = shiftMonth(current.year, current.month, -1)
  const congresso = `${current.year}-${String(current.month).padStart(2, '0')}-01`
  const ensaio = `${previous.year}-${String(previous.month).padStart(2, '0')}-20`

  return [
    {
      id: 'fiado-1',
      person: 'Pedro Henrique',
      cantinaName: 'Congresso de jovens',
      cantinaDate: congresso,
      description: 'Refrigerante e salgado',
      amountCents: 1400,
      status: 'OPEN',
    },
    {
      id: 'fiado-2',
      person: 'Pedro Henrique',
      cantinaName: 'Ensaio do coral',
      cantinaDate: ensaio,
      description: 'Bolo de pote',
      amountCents: 500,
      status: 'OPEN',
    },
    {
      id: 'fiado-3',
      person: 'Júlia Ramos',
      cantinaName: 'Congresso de jovens',
      cantinaDate: congresso,
      description: 'Cachorro-quente e suco',
      amountCents: 1000,
      status: 'OPEN',
    },
    {
      id: 'fiado-4',
      person: 'Gabriel Lima',
      cantinaName: 'Congresso de jovens',
      cantinaDate: congresso,
      description: 'Pastel e refrigerante',
      amountCents: 900,
      status: 'OPEN',
    },
    {
      id: 'fiado-5',
      person: 'Ana Clara Souza',
      cantinaName: 'Ensaio do coral',
      cantinaDate: ensaio,
      description: 'Salgado e suco',
      amountCents: 2500,
      status: 'PAID',
    },
  ]
}
