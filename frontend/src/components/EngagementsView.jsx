import { useEffect, useState } from 'react'
import { getEngagements } from '../api.js'
import EngagementTable from './EngagementTable.jsx'
import EngagementDetail from './EngagementDetail.jsx'

export default function EngagementsView({
  canAddVulnerabilities = false,
  canAssignAuditors = false,
  canMarkFixed = false,
  statusActions = [],
  uploadKinds = [],
}) {
  const [engagements, setEngagements] = useState([])
  const [error, setError] = useState('')
  const [selected, setSelected] = useState(null)

  // Es torna a carregar cada cop que tornem a la llista, per veure els canvis.
  useEffect(() => {
    if (selected) return
    getEngagements()
      .then(setEngagements)
      .catch((err) => setError(err.message))
  }, [selected])

  if (error) return <p role="alert">{error}</p>
  if (selected) {
    return (
      <EngagementDetail
        engagement={selected}
        onBack={() => setSelected(null)}
        canAddVulnerabilities={canAddVulnerabilities}
        canAssignAuditors={canAssignAuditors}
        canMarkFixed={canMarkFixed}
        statusActions={statusActions}
        uploadKinds={uploadKinds}
      />
    )
  }
  return <EngagementTable engagements={engagements} onSelect={setSelected} />
}