import { useState } from 'react'
import VulnerabilityList from './VulnerabilityList.jsx'
import VulnerabilityForm from './VulnerabilityForm.jsx'
import CommentsSection from './CommentsSection.jsx'
import AssignAuditorsForm from './AssignAuditorsForm.jsx'

export default function EngagementDetail({ engagement, onBack, canAddVulnerabilities, canAssignAuditors }) {
  // L'encarrec pot canviar (per exemple, d'estat en assignar auditors).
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
      {canAssignAuditors && <AssignAuditorsForm engagementId={current.id} onAssigned={setCurrent} />}
      <h4>Vulnerabilitats</h4>
      <VulnerabilityList key={reloadKey} engagementId={current.id} />
      {canAddVulnerabilities && (
        <VulnerabilityForm engagementId={current.id} onCreated={() => setReloadKey(reloadKey + 1)} />
      )}
      <CommentsSection engagementId={current.id} />
    </section>
  )
}