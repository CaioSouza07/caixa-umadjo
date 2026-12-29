import { API_URL } from '../config/env.js'
import { readSession } from './storage.js'

export class ApiError extends Error {
  constructor(message, { status = 0, details = [] } = {}) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.details = details
  }
}

const NETWORK_ERROR = 'Não foi possível conectar ao servidor'

let unauthorizedHandler = null

export function onUnauthorized(handler) {
  unauthorizedHandler = handler
  return () => {
    if (unauthorizedHandler === handler) unauthorizedHandler = null
  }
}

function requestBody(body) {
  if (body === undefined) return { payload: undefined, contentType: null }
  if (body instanceof FormData) return { payload: body, contentType: null }
  return { payload: JSON.stringify(body), contentType: 'application/json' }
}

async function readBody(response, responseType) {
  if (responseType !== 'blob') return response.json().catch(() => null)
  try {
    return await response.blob()
  } catch {
    throw new ApiError(NETWORK_ERROR)
  }
}

export async function http(path, { method = 'GET', body, auth = true, responseType = 'json' } = {}) {
  const { payload, contentType } = requestBody(body)
  const headers = { Accept: responseType === 'blob' ? '*/*' : 'application/json' }
  if (contentType) headers['Content-Type'] = contentType

  const session = auth ? readSession() : null
  if (session?.token) headers.Authorization = `Bearer ${session.token}`

  let response
  try {
    response = await fetch(`${API_URL}${path}`, { method, headers, body: payload })
  } catch {
    throw new ApiError(NETWORK_ERROR)
  }

  if (!response.ok) {
    const data = await response.json().catch(() => null)
    if (response.status === 401 && session) unauthorizedHandler?.()
    throw new ApiError(data?.message || 'Erro inesperado. Tente novamente.', {
      status: response.status,
      details: data?.details ?? [],
    })
  }

  return readBody(response, responseType)
}
