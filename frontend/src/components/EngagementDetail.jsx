import { useState } from 'react'
import VulnerabilityList from './VulnerabilityList.jsx'
import VulnerabilityForm from './VulnerabilityForm.jsx'
import CommentsSection from './CommentsSection.jsx'

export default function EngagementDetail({ engagement, onBack, canAddVulnerabilities }) {
  // Quan canvia, la llista de vulnerabilitats es torna a carregar.
  const [reloadKey, setReloadKey] = useState(0)

  return (
    <section>
      <button onClick={onBack}>Tornar</button>
      <h3>
        Encarrec {engagement.id}: {engagement.auditType}
      </h3>
      <p>
        Client: {engagement.clientOrganizationName} · Sistemes: {engagement.systems} · Estat: {engagement.status}
      </p>
      <h4>Vulnerabilitats</h4>
      <VulnerabilityList key={reloadKey} engagementId={engagement.id} />
      {canAddVulnerabilities && (
        <VulnerabilityForm engagementId={engagement.id} onCreated={() => setReloadKey(reloadKey + 1)} />
      )}
      <CommentsSection engagementId={engagement.id} />
    </section>
  )
}