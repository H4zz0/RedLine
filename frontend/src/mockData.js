// Dades inventades per treballar sense backend. Segueixen EXACTAMENT el contracte de l'API.
// Aqui no hi ha cap contrasenya: en mode mock s'accepta qualsevol text no buit.

export const mockUsers = [
  { id: 1, email: 'client@redline.test',  role: 'CLIENT',  organizationId: 2, organizationName: 'Empresa A' },
  { id: 2, email: 'client2@redline.test', role: 'CLIENT',  organizationId: 3, organizationName: 'Empresa B' },
  { id: 3, email: 'auditor@redline.test', role: 'AUDITOR', organizationId: 1, organizationName: 'Consultora' },
  { id: 4, email: 'admin@redline.test',   role: 'ADMIN',   organizationId: 1, organizationName: 'Consultora' },
]

export const mockEngagements = [
  { id: 1, clientOrganizationName: 'Empresa A', auditType: 'Pentest web',  systems: 'app.empresa-a.test', status: 'SOLICITAT',  startDate: '2027-01-15', endDate: '2027-01-30', assignedAuditorIds: [] },
  { id: 2, clientOrganizationName: 'Empresa A', auditType: 'Pentest xarxa', systems: '10.0.0.0/24',        status: 'EN_EXECUCIO', startDate: '2027-02-01', endDate: '2027-02-10', assignedAuditorIds: [3] },
  { id: 3, clientOrganizationName: 'Empresa B', auditType: 'Pentest web',  systems: 'portal.empresa-b.test', status: 'ABAST_ACORDAT', startDate: '2027-01-20', endDate: '2027-02-05', assignedAuditorIds: [3] },
]

// engagementId nomes serveix per saber de quin encarrec es cada element en mode mock.
export const mockVulnerabilities = [
  { id: 1, engagementId: 2, description: 'Servei SSH amb la contrasenya per defecte', severity: 'ALTA', affectedSystem: '10.0.0.5', recommendation: 'Canviar la contrasenya i entrar amb claus', fixStatus: 'OBERTA' },
  { id: 2, engagementId: 2, description: 'Servidor web amb una versio antiga', severity: 'MITJANA', affectedSystem: '10.0.0.8', recommendation: 'Actualitzar a la darrera versio', fixStatus: 'ARREGLADA' },
  { id: 3, engagementId: 3, description: 'El cercador mostra el text sense escapar (XSS)', severity: 'CRITICA', affectedSystem: 'portal.empresa-b.test', recommendation: 'Escapar la sortida i validar l\'entrada', fixStatus: 'OBERTA' },
]

export const mockComments = [
  { id: 1, engagementId: 2, authorEmail: 'auditor@redline.test', body: 'Comencem les proves dilluns al mati.', createdAt: '2027-02-01T09:00:00' },
  { id: 2, engagementId: 2, authorEmail: 'client@redline.test', body: 'D\'acord, gracies.', createdAt: '2027-02-01T10:30:00' },
]