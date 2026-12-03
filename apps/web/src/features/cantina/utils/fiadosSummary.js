export function summarizeFiados(fiados, topLimit = 3) {
  const totalsByPerson = new Map()

  for (const fiado of fiados) {
    if (fiado.status !== 'OPEN') continue
    totalsByPerson.set(fiado.person, (totalsByPerson.get(fiado.person) ?? 0) + fiado.amountCents)
  }

  const debtors = [...totalsByPerson]
    .map(([person, amountCents]) => ({ person, amountCents }))
    .sort((a, b) => b.amountCents - a.amountCents || a.person.localeCompare(b.person, 'pt-BR'))

  return {
    openCents: debtors.reduce((total, debtor) => total + debtor.amountCents, 0),
    peopleCount: debtors.length,
    topDebtors: debtors.slice(0, topLimit),
  }
}
