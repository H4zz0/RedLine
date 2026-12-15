import { useEffect, useState } from 'react'
import { logout, getMe, getEngagements } from './api.js'
import LoginForm from './components/LoginForm.jsx'
import Header from './components/Header.jsx'
import EngagementTable from './components/EngagementTable.jsx'

function EngagementList({ user, onLogout }) {
  const [engagements, setEngagements] = useState([])
  const [error, setError] = useState('')

  useEffect(() => {
    getEngagements()
      .then(setEngagements)
      .catch((err) => setError(err.message))
  }, [])

  return (
    <div>
      <h1>Encarrecs</h1>
      <Header user={user} onLogout={onLogout} />
      {error ? <p role="alert">{error}</p> : <EngagementTable engagements={engagements} />}
    </div>
  )
}

export default function App() {
  const [user, setUser] = useState(null)
  const [checking, setChecking] = useState(true)

  useEffect(() => {
    getMe()
      .then(setUser)
      .catch(() => setUser(null))
      .finally(() => setChecking(false))
  }, [])

  async function handleLogout() {
    await logout()
    setUser(null)
  }

  if (checking) return <p>Carregant...</p>
  if (!user) return <LoginForm onLogged={setUser} />
  return <EngagementList user={user} onLogout={handleLogout} />
}