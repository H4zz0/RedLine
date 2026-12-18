import { useState } from 'react'
import { assignAuditors } from '../api.js'

export default function AssignAuditorsForm({ engagementId, onAssigned }) {
  const [ids, setIds] = useState('')
  const [error, setError] = useState('')
  const [sending, setSending] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    const auditorIds = ids
      .split(',')
      .map((s) => s.trim())
      .filter((s) => s !== '')
      .map(Number)
    if (auditorIds.length === 0 || auditorIds.some((n) => !Number.isInteger(n) || n <= 0)) {
      setError("Escriu els ids dels auditors separats per comes, per exemple: 3")
      return
    }
    setSending(true)
    try {
      const updated = await assignAuditors(engagementId, auditorIds)
      setIds('')
      onAssigned(updated)
    } catch (err) {
      setError(err.message)
    } finally {
      setSending(false)
    }
  }

  return (
    <form className="inline-form" onSubmit={handleSubmit}>
      <h4>Assignar auditors</h4>
      <label>
        Ids dels auditors (separats per comes)
        <input value={ids} onChange={(e) => setIds(e.target.value)} required />
      </label>
      <button type="submit" disabled={sending}>
        Assignar
      </button>
      {error && <p role="alert">{error}</p>}
    </form>
  )
}