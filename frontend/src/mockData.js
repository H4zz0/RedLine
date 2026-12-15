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
