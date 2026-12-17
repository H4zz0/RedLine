import { useEffect, useState } from 'react'
import { getEngagements } from '../api.js'
import EngagementTable from './EngagementTable.jsx'
import EngagementDetail from './EngagementDetail.jsx'

export default function EngagementsView({ canAddVulnerabilities = false }) {
  const [engagements, setEngagements] = useState([])
  const [error, setError] = useState('')
  const [selected, setSelected] = useState(null)

  useEffect(() => {
    getEngagements()
      .then(setEngagements)
      .catch((err) => setError(err.message))
  }, [])

  if (error) return <p role="alert">{error}</p>
  if (selected) {
    return (
      <EngagementDetail
        engagement={selected}
        onBack={() => setSelected(null)}
        canAddVulnerabilities={canAddVulnerabilities}
      />
    )
  }
  return <EngagementTable engagements={engagements} onSelect={setSelected} />
}