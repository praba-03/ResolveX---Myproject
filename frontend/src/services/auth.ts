const TOKEN_KEY = 'resolvex.jwt'

interface JwtPayload {
  exp?: number
  role?: string
  sub?: string
}

export type UserRole = 'ADMIN' | 'USER' | 'TECHNICIAN'

function decodePayload(token: string): JwtPayload | null {
  try {
    const payload = token.split('.')[1]
    if (!payload) return null

    const normalizedPayload = payload.replaceAll('-', '+').replaceAll('_', '/')
    return JSON.parse(
      decodeURIComponent(
        Array.from(atob(normalizedPayload), (character) =>
          `%${character.charCodeAt(0).toString(16).padStart(2, '0')}`,
        ).join(''),
      ),
    ) as JwtPayload
  } catch {
    return null
  }
}

export function getStoredToken() {
  return sessionStorage.getItem(TOKEN_KEY)
}

export function storeToken(token: string) {
  sessionStorage.setItem(TOKEN_KEY, token)
}

export function clearStoredToken() {
  sessionStorage.removeItem(TOKEN_KEY)
}

export function hasValidStoredToken() {
  const token = getStoredToken()

  if (!token) return false

  const payload = decodePayload(token)

  return (
    payload !== null &&
    typeof payload.exp === 'number' &&
    payload.exp * 1000 > Date.now()
  )
}

export function getAuthenticatedRole(): UserRole | null {
  const token = getStoredToken()
  if (!token) return null

  const payload = decodePayload(token)
  if (
    payload?.role === 'ADMIN' ||
    payload?.role === 'USER' ||
    payload?.role === 'TECHNICIAN'
  ) {
    return payload.role
  }

  return null
}

export function getAuthenticatedEmail(): string | null {
  const token = getStoredToken()
  if (!token) return null

  const payload = decodePayload(token)
  if (typeof payload?.sub === 'string' && payload.sub.trim() !== '') {
    return payload.sub.trim()
  }

  return null
}
