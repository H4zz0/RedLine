import { useState } from 'react'
import { changeStatus } from '../api.js'

// Mostra nomes els botons que toquen a aquest perfil en l'estat actual de l'encarrec.
// Amagar-los es comoditat: qui decideix de veritat es el servidor.
export default function StatusActions({ engagement, actions, onChanged }) {
  const [error, setError] = useState('')
  const [sending, setSending] = useState(false)

  const available = actions.filter((a) => a.from === engagement.status)
  if (available.length === 0) return null

  async function handleClick(to) {
    setError('')
    setSending(true)
    try {
      onChanged(await changeStatus(engagement.id, to))
    } catch (err) {
      setError(err.message)
    } finally {
      setSending(false)
    }
  }

  return (
    <div className="status-actions">
      {available.map((a) => (
        <button key={a.to} onClick={() => handleClick(a.to)} disabled={sending}>
          {a.label}
        </button>
      ))}
      {error && <p role="alert">{error}</p>}
    </div>
  )
}