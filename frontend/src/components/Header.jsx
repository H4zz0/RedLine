export default function Header({ user, onLogout }) {
  return (
    <header>
      <p>
        Sessio de {user.email} ({user.role}, {user.organizationName}){' '}
        <button onClick={onLogout}>Sortir</button>
      </p>
    </header>
  )
}