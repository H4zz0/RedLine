import { mockUsers, mockEngagements } from './mockData.js'

// true  = treballes amb dades inventades (no cal backend)
// false = crides a l'API real de l'Hamza
const USE_MOCK = true

let mockSessionUser = null

function readCookie(name) {
  const part = document.cookie.split('; ').find((c) => c.startsWith(name + '='))
  return part ? decodeURIComponent(part.split('=')[1]) : null
}

async function request(path, options = {}) {
  const headers = { 'Content-Type': 'application/json' }
  // Si el servidor ens ha donat un token CSRF, l'enviem a les peticions que modifiquen coses.
  const csrf = readCookie('XSRF-TOKEN')
  if (csrf && options.method && options.method !== 'GET') {
    headers['X-XSRF-TOKEN'] = csrf
  }
  const resp = await fetch('/api' + path, { credentials: 'include', headers, ...options })
  if (!resp.ok) {
    let message = 'Error ' + resp.status
    try {
      const body = await resp.json()
      message = body.message || message
    } catch {
      // la resposta no tenia cos JSON; ens quedem amb el missatge per defecte
    }
    const err = new Error(message)
    err.status = resp.status
    throw err
  }
  return resp.status === 204 ? null : resp.json()
}

export async function login(email, password) {
  if (USE_MOCK) {
    const user = mockUsers.find((u) => u.email === email)
    if (!user || !password) {
      const err = new Error('Credencials incorrectes')
      err.status = 401
      throw err
    }
    mockSessionUser = user
    return user
  }
  return request('/auth/login', { method: 'POST', body: JSON.stringify({ email, password }) })
}

export async function logout() {
  if (USE_MOCK) {
    mockSessionUser = null
    return null
  }
  return request('/auth/logout', { method: 'POST' })
}

export async function getMe() {
  if (USE_MOCK) {
    if (!mockSessionUser) {
      const err = new Error('No hi ha sessio')
      err.status = 401
      throw err
    }
    return mockSessionUser
  }
  return request('/auth/me')
}

export async function getEngagements() {
  if (USE_MOCK) {
    if (!mockSessionUser) {
      const err = new Error('No hi ha sessio')
      err.status = 401
      throw err
    }
    const u = mockSessionUser
    if (u.role === 'ADMIN') return mockEngagements
    if (u.role === 'AUDITOR') return mockEngagements.filter((e) => e.assignedAuditorIds.includes(u.id))
    return mockEngagements.filter((e) => e.clientOrganizationName === u.organizationName)
  }
  return request('/engagements')
}
