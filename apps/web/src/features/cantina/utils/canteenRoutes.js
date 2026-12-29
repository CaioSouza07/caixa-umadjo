export const CANTEEN_PATH = '/cantina'
export const TAB_PARAM = 'aba'
export const FIADOS_TAB = 'fiados'
export const CANTEENS_TAB = 'cantinas'
export const FIADOS_TAB_LINK = `${CANTEEN_PATH}?${TAB_PARAM}=${FIADOS_TAB}`

const DETAIL_PATH = /^\/cantina\/[^/]+\/?$/

export function canteenPath(id) {
  return `${CANTEEN_PATH}/${encodeURIComponent(id)}`
}

export const FOCUS_MAIN_STATE = { focusMain: true }

export function yearOfDate(date) {
  return Number(String(date).slice(0, 4))
}

export function savedCanteenPath(canteen, shownYear) {
  if (shownYear == null || yearOfDate(canteen.date) === shownYear) return null
  return canteenPath(canteen.id)
}

export function readTab(searchParams) {
  return searchParams.get(TAB_PARAM) === FIADOS_TAB ? FIADOS_TAB : CANTEENS_TAB
}

export function isCanteenDetailPath(pathname) {
  return DETAIL_PATH.test(pathname)
}

export function newActionFor(pathname, searchParams, currentCanteen) {
  if ((pathname === CANTEEN_PATH || pathname === `${CANTEEN_PATH}/`) && readTab(searchParams) === CANTEENS_TAB) {
    return 'canteen'
  }
  if (isCanteenDetailPath(pathname) && currentCanteen) return 'fiado'
  return 'transaction'
}

export const NEW_ACTION_LABELS = {
  canteen: 'Nova cantina',
  fiado: 'Adicionar fiado',
  transaction: 'Novo lançamento',
}

export function transactionCanteenLink(transaction) {
  return transaction.canteenId ? canteenPath(transaction.canteenId) : CANTEEN_PATH
}
