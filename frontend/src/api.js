import { mockUsers, mockEngagements, mockVulnerabilities, mockComments } from './mockData.js'

// true  = treballes amb dades inventades (no cal backend)
// false = crides a l'API real de l'Hamza
const USE_MOCK = false

let mockSessionUser = null

function readCookie(name) {
  const part = document.cookie.split('; ').find((c) => c.startsWith(name + '='))
  return part ? decodeURIComponent(part.split('=')[1]) : null
}

let onUnauthorized = null

export function setOnUnauthorized(callback) {
  onUnauthorized = callback
}

async function request(path, options = {}) {
  // Amb FormData (fitxers) no posem Content-Type: el navegador hi posa multipart amb el separador.
  const headers = options.body instanceof FormData ? {} : { 'Content-Type': 'application/json' }
  // Si el servidor ens ha donat un token CSRF, l'enviem a les peticions que modifiquen coses.
  const csrf = readCookie('XSRF-TOKEN')
  if (csrf && options.method && options.method !== 'GET') {
    headers['X-XSRF-TOKEN'] = csrf
  }
  const resp = await fetch('/api' + path, { credentials: 'include', headers, ...options })
  if (!resp.ok) {
    // 401 fora del login i del /me: la sessio s'ha perdut, tornem al login.
    if (resp.status === 401 && onUnauthorized && path !== '/auth/login' && path !== '/auth/me') {
      onUnauthorized()
    }
    let message = 'Error ' + resp.status
    if (resp.status === 403) {
      message = 'No tens permis'
    } else if (resp.status >= 500) {
      // Mai mostrem detalls interns del servidor.
      message = 'Error del servidor. Torna-ho a provar.'
    } else {
      try {
        const body = await resp.json()
        message = body.message || message
      } catch {
        // la resposta no tenia cos JSON; ens quedem amb el missatge per defecte
      }
    }
    const err = new Error(message)
    err.status = resp.status
    throw err
  }
  return resp.status === 204 ? null : resp.json()
}

// ---- Ajudes del mode mock (simulen el que fara el servidor) ----

function mockError(status, message) {
  const err = new Error(message)
  err.status = status
  return err
}

// Retorna l'usuari i l'encarrec si l'usuari hi te acces. Si no, llanca 401, 403 o 404.
function mockCheckAccess(engagementId) {
  const u = mockSessionUser
  if (!u) throw mockError(401, 'No hi ha sessio')
  const e = mockEngagements.find((x) => x.id === engagementId)
  if (!e) throw mockError(404, 'No existeix')
  const allowed =
    u.role === 'ADMIN' ||
    (u.role === 'AUDITOR' && e.assignedAuditorIds.includes(u.id)) ||
    (u.role === 'CLIENT' && e.clientOrganizationName === u.organizationName)
  if (!allowed) throw mockError(403, 'No tens permis')
  return { u, e }
}

// ---- Sessio ----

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
  // E1: despres d'un logout la cookie XSRF-TOKEN ja no hi es.
  // Un GET qualsevol fa que el servidor en doni una de nova. Pot tornar 401: no passa res.
  if (!readCookie('XSRF-TOKEN')) {
    await fetch('/api/auth/me', { credentials: 'include' })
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

// ---- Encarrecs ----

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

export async function assignAuditors(engagementId, auditorIds) {
  if (USE_MOCK) {
    const { u, e } = mockCheckAccess(engagementId)
    if (u.role !== 'ADMIN') throw mockError(403, 'No tens permis')
    e.assignedAuditorIds = auditorIds
    e.status = 'ABAST_ACORDAT'
    return e
  }
  return request('/engagements/' + engagementId + '/auditors', {
    method: 'PUT',
    body: JSON.stringify({ auditorIds }),
  })
}

// Nomes l'admin. El servidor torna nomes id i correu (E5).
export async function getAuditors() {
  if (USE_MOCK) {
    return mockUsers.filter((u) => u.role === 'AUDITOR').map((u) => ({ id: u.id, email: u.email }))
  }
  return request('/users?role=AUDITOR')
}

export async function changeStatus(engagementId, status) {
  if (USE_MOCK) {
    const { e } = mockCheckAccess(engagementId)
    e.status = status
    return e
  }
  return request('/engagements/' + engagementId + '/status', {
    method: 'PUT',
    body: JSON.stringify({ status }),
  })
}

// ---- Fitxers (R04) ----

export async function getFiles(engagementId) {
  if (USE_MOCK) {
    mockCheckAccess(engagementId)
    return []
  }
  return request('/engagements/' + engagementId + '/files')
}

export async function uploadFile(engagementId, kind, file) {
  if (USE_MOCK) throw mockError(400, 'Els fitxers no funcionen en mode mostra')
  const form = new FormData()
  form.append('file', file)
  form.append('kind', kind)
  return request('/engagements/' + engagementId + '/files', { method: 'POST', body: form })
}

// La baixada la fa el navegador amb un enllac normal. El servidor comprova el propietari (E04).
export function fileDownloadUrl(fileId) {
  return '/api/files/' + fileId
}

export async function createEngagement(data) {
  if (USE_MOCK) {
    const u = mockSessionUser
    if (!u) throw mockError(401, 'No hi ha sessio')
    if (u.role !== 'CLIENT') throw mockError(403, 'No tens permis')
    const created = {
      id: mockEngagements.length + 1,
      clientOrganizationName: u.organizationName,
      ...data,
      status: 'SOLICITAT',
      assignedAuditorIds: [],
    }
    mockEngagements.push(created)
    return created
  }
  return request('/engagements', { method: 'POST', body: JSON.stringify(data) })
}

// ---- Vulnerabilitats (R03) ----

export async function getVulnerabilities(engagementId) {
  if (USE_MOCK) {
    mockCheckAccess(engagementId)
    return mockVulnerabilities.filter((v) => v.engagementId === engagementId)
  }
  return request('/engagements/' + engagementId + '/vulnerabilities')
}

export async function createVulnerability(engagementId, data) {
  if (USE_MOCK) {
    const { u, e } = mockCheckAccess(engagementId)
    // Nomes l'auditor assignat pot afegir vulnerabilitats.
    if (u.role !== 'AUDITOR' || !e.assignedAuditorIds.includes(u.id)) {
      throw mockError(403, 'No tens permis')
    }
    const created = { id: mockVulnerabilities.length + 1, engagementId, ...data, fixStatus: 'OBERTA' }
    mockVulnerabilities.push(created)
    return created
  }
  return request('/engagements/' + engagementId + '/vulnerabilities', {
    method: 'POST',
    body: JSON.stringify(data),
  })
}

export async function markVulnerabilityFixed(engagementId, vulnerabilityId) {
  if (USE_MOCK) {
    const { u } = mockCheckAccess(engagementId)
    if (u.role !== 'CLIENT') throw mockError(403, 'No tens permis')
    const v = mockVulnerabilities.find((x) => x.id === vulnerabilityId && x.engagementId === engagementId)
    if (!v) throw mockError(404, 'No existeix')
    v.fixStatus = 'ARREGLADA'
    return v
  }
  return request('/engagements/' + engagementId + '/vulnerabilities/' + vulnerabilityId + '/fix', {
    method: 'PUT',
  })
}

// ---- Comentaris (R03) ----

export async function getComments(engagementId) {
  if (USE_MOCK) {
    mockCheckAccess(engagementId)
    return mockComments.filter((c) => c.engagementId === engagementId)
  }
  return request('/engagements/' + engagementId + '/comments')
}

export async function createComment(engagementId, body) {
  if (USE_MOCK) {
    const { u } = mockCheckAccess(engagementId)
    const created = {
      id: mockComments.length + 1,
      engagementId,
      authorEmail: u.email,
      body,
      createdAt: new Date().toISOString(),
    }
    mockComments.push(created)
    return created
  }
  return request('/engagements/' + engagementId + '/comments', {
    method: 'POST',
    body: JSON.stringify({ body }),
  })
}