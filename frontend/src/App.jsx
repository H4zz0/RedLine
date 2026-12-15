import { useEffect, useState } from 'react'
import { login, logout, getMe, getEngagements } from './api.js'

function LoginForm({ onLogged }) {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    try {
      onLogged(await login(email, password))
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <form onSubmit={handleSubmit}>
      <h1>RedLine</h1>
      <p>
        <label>
          Correu <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
        </label>
      </p>
      <p>
        <label>
          Contrasenya{' '}
          <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} required />
        </label>
      </p>
      <button type="submit">Entrar</button>
      {error && <p role="alert">{error}</p>}
    </form>
  )
}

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
