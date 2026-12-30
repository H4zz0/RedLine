import { useState } from 'react'
import VulnerabilityList from './VulnerabilityList.jsx'
import VulnerabilityForm from './VulnerabilityForm.jsx'
import CommentsSection from './CommentsSection.jsx'
import AssignAuditorsForm from './AssignAuditorsForm.jsx'
import StatusActions from './StatusActions.jsx'
import FilesSection from './FilesSection.jsx'

export default function EngagementDetail({
  engagement,
  onBack,
  canAddVulnerabilities,
  canAssignAuditors,
  canMarkFixed = false,
  statusActions = [],
  uploadKinds = [],
}) {
  // L'encarrec pot canviar (d'estat o en assignar auditors).
  const [current, setCurrent] = useState(engagement)
  // Quan canvia, la llista de vulnerabilitats es torna a carregar.
  const [reloadKey, setReloadKey] = useState(0)

  return (
    <section>
      <button onClick={onBack}>Tornar</button>
      <h3>
        Encarrec {current.id}: {current.auditType}
      </h3>
      <p>
        Client: {current.clientOrganizationName} · Sistemes: {current.systems} · Estat: {current.status}
      </p>
      <StatusActions engagement={current} actions={statusActions} onChanged={setCurrent} />
      {/* E4: nomes es pot assignar en SOLICITAT (el servidor tambe ho comprova). */}
      {canAssignAuditors && current.status === 'SOLICITAT' && (
        <AssignAuditorsForm engagementId={current.id} onAssigned={setCurrent} />
      )}
      <h4>Vulnerabilitats</h4>
      <VulnerabilityList key={reloadKey} engagementId={current.id} canMarkFixed={canMarkFixed} />
      {/* E2: nomes es poden afegir vulnerabilitats en execucio (el servidor tambe ho comprova). */}
      {canAddVulnerabilities && current.status === 'EN_EXECUCIO' && (
        <VulnerabilityForm engagementId={current.id} onCreated={() => setReloadKey(reloadKey + 1)} />
      )}
      <FilesSection engagementId={current.id} uploadKinds={uploadKinds} />
      <CommentsSection engagementId={current.id} />
    </section>
  )
}