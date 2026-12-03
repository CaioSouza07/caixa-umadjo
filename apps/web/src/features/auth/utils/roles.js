const ROLE_LABELS = {
  ADMIN: 'Administrador',
  COMMON: 'Membro',
}

export function roleLabel(role) {
  return ROLE_LABELS[role] ?? ''
}
