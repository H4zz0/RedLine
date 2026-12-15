import { useEffect, useState } from 'react'
import { getEngagements } from '../api.js'
import EngagementTable from './EngagementTable.jsx'

export default function EngagementsView() {
  const [engagements, setEngagements] = useState([])
  const [error, setError] = useState('')

  useEffect(() => {
    getEngagements()
      .then(setEngagements)
      .catch((err) => setError(err.message))
  }, [])

  if (error) return <p role="alert">{error}</p>
  return <EngagementTable engagements={engagements} />
}