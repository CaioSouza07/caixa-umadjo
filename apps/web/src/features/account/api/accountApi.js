import { http } from '../../../lib/http.js'

export function updateProfile({ name }) {
  return http('/users/me', { method: 'PATCH', body: { name } })
}

export function changePassword({ currentPassword, newPassword }) {
  return http('/users/me/password', { method: 'PUT', body: { currentPassword, newPassword } })
}
