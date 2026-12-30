import { useState } from 'react'
import EngagementsView from '../components/EngagementsView.jsx'
import RequestEngagementForm from '../components/RequestEngagementForm.jsx'

// Canvi d'estat que pot fer el client de l'encarrec.
const CLIENT_ACTIONS = [{ from: 'INFORME_LLIURAT', to: 'TANCAT', label: 'Tancar' }]

export default function ClientPage() {
  const [showForm, setShowForm] = useState(false)
  // Quan canvia, la llista d'encarrecs es torna a carregar.
  const [reloadKey, setReloadKey] = useState(0)

  function handleCreated() {
    setShowForm(false)
    setReloadKey(reloadKey + 1)
  }

  return (
    <section>
      <h2>Els meus encarrecs</h2>
      {showForm ? (
        <RequestEngagementForm onCreated={handleCreated} onCancel={() => setShowForm(false)} />
      ) : (
        <button onClick={() => setShowForm(true)}>Demanar auditoria</button>
      )}
      <EngagementsView
        key={reloadKey}
        canMarkFixed
        statusActions={CLIENT_ACTIONS}
        uploadKinds={['AUTORITZACIO']}
      />
    </section>
  )
}