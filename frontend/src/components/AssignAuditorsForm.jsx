import { useEffect, useState } from 'react'
import { assignAuditors, getAuditors } from '../api.js'

export default function AssignAuditorsForm({ engagementId, onAssigned }) {
  const [auditors, setAuditors] = useState([])
  const [auditorId, setAuditorId] = useState('')
  const [error, setError] = useState('')
  const [sending, setSending] = useState(false)

  // E5: la llista d'auditors ve del servidor, ja no cal escriure l'id a ma.
  useEffect(() => {
    getAuditors()
      .then((list) => {
        setAuditors(list)
        if (list.length > 0) setAuditorId(String(list[0].id))
      })
      .catch((err) => setError(err.message))
  }, [])

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    if (!auditorId) {
      setError('Tria un auditor.')
      return
    }
    setSending(true)
    try {
      onAssigned(await assignAuditors(engagementId, [Number(auditorId)]))
    } catch (err) {
      setError(err.message)
    } finally {
      setSending(false)
    }
  }

  return (
    <form className="inline-form" onSubmit={handleSubmit}>
      <h4>Assignar auditor</h4>
      {auditors.length === 0 ? (
        <p>No hi ha cap auditor disponible.</p>
      ) : (
        <label>
          Auditor
          <select value={auditorId} onChange={(e) => setAuditorId(e.target.value)}>
            {auditors.map((a) => (
              <option key={a.id} value={a.id}>
                {a.email}
              </option>
            ))}
          </select>
        </label>
      )}
      <button type="submit" disabled={sending || auditors.length === 0}>
        Assignar
      </button>
      {error && <p role="alert">{error}</p>}
    </form>
  )
}