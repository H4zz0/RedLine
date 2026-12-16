import { useEffect, useState } from 'react'
import { logout, getMe, setOnUnauthorized } from './api.js'
import LoginForm from './components/LoginForm.jsx'
import Header from './components/Header.jsx'
import ClientPage from './pages/ClientPage.jsx'
import AuditorPage from './pages/AuditorPage.jsx'
import AdminPage from './pages/AdminPage.jsx'

function PageForRole({ role }) {
  if (role === 'CLIENT') return <ClientPage />
  if (role === 'AUDITOR') return <AuditorPage />
  if (role === 'ADMIN') return <AdminPage />
  return <p>Perfil desconegut.</p>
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

  // Si el servidor diu 401 en qualsevol pantalla, tornem al login.
  useEffect(() => {
    setOnUnauthorized(() => setUser(null))
    return () => setOnUnauthorized(null)
  }, [])

  async function handleLogout() {
    await logout()
    setUser(null)
  }

  if (checking) return <p>Carregant...</p>
  if (!user) return <LoginForm onLogged={setUser} />

  return (
    <div>
      <h1>RedLine</h1>
      <Header user={user} onLogout={handleLogout} />
      <PageForRole role={user.role} />
    </div>
  )
}