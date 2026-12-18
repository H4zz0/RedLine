import EngagementsView from '../components/EngagementsView.jsx'

export default function AdminPage() {
  return (
    <section>
      <h2>Tots els encarrecs</h2>
      {/* Nomes l'admin veu el formulari. Igualment, el servidor ho torna a comprovar (403, amenaca E06). */}
      <EngagementsView canAssignAuditors />
    </section>
  )
}