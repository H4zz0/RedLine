import VulnerabilityList from './VulnerabilityList.jsx'

export default function EngagementDetail({ engagement, onBack }) {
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
      <VulnerabilityList engagementId={engagement.id} />
    </section>
  )
}