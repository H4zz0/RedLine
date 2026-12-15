import { useState } from 'react'
import { login } from '../api.js'

export default function LoginForm({ onLogged }) {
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