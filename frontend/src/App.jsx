import { useEffect, useState } from 'react'
import { logout, getMe, getEngagements } from './api.js'
import LoginForm from './components/LoginForm.jsx'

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
      <p>
        Sessio de {user.email} ({user.role}, {user.organizationName}){' '}
        <button onClick={onLogout}>Sortir</button>
      </p>
      {error && <p role="alert">{error}</p>}
      {engagements.length === 0 && !error && <p>No hi ha cap encarrec.</p>}
      {engagements.length > 0 && (
        <table>
          <thead>
            <tr>
              <th>Id</th>
              <th>Client</th>
              <th>Tipus</th>
              <th>Sistemes</th>
              <th>Estat</th>
              <th>Inici</th>
              <th>Fi</th>
            </tr>
          </thead>
          <tbody>
            {engagements.map((e) => (
              <tr key={e.id}>
                <td>{e.id}</td>
                <td>{e.clientOrganizationName}</td>
                <td>{e.auditType}</td>
                <td>{e.systems}</td>
                <td>{e.status}</td>
                <td>{e.startDate}</td>
                <td>{e.endDate}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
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