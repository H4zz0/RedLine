import { useState } from 'react'
import { createEngagement } from '../api.js'

export default function RequestEngagementForm({ onCreated, onCancel }) {
  const [auditType, setAuditType] = useState('')
  const [systems, setSystems] = useState('')
  const [startDate, setStartDate] = useState('')
  const [endDate, setEndDate] = useState('')
  const [error, setError] = useState('')
  const [sending, setSending] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    // El servidor tambe ho comprova; aqui nomes avisem abans d'enviar.
    if (endDate < startDate) {
      setError("La data de fi no pot ser anterior a la d'inici.")
      return
    }
    setSending(true)
    try {
      await createEngagement({ auditType, systems, startDate, endDate })
      onCreated()
    } catch (err) {
      setError(err.message)
    } finally {
      setSending(false)
    }
  }

  return (
    <form className="inline-form" onSubmit={handleSubmit}>
      <h4>Demanar una auditoria</h4>
      <label>
        Tipus d'auditoria
        <input value={auditType} onChange={(e) => setAuditType(e.target.value)} maxLength={60} required />
      </label>
      <label>
        Sistemes a analitzar
        <textarea value={systems} onChange={(e) => setSystems(e.target.value)} maxLength={500} required />
      </label>
      <label>
        Data d'inici
        <input type="date" value={startDate} onChange={(e) => setStartDate(e.target.value)} required />
      </label>
      <label>
        Data de fi
        <input type="date" value={endDate} onChange={(e) => setEndDate(e.target.value)} required />
      </label>
      <button type="submit" disabled={sending}>
        Enviar la peticio
      </button>{' '}
      <button type="button" onClick={onCancel}>
        Cancel·lar
      </button>
      {error && <p role="alert">{error}</p>}
    </form>
  )
}