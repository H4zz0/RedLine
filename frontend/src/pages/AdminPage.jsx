import EngagementsView from '../components/EngagementsView.jsx'

// L'admin tambe pot tancar un encarrec amb l'informe lliurat.
const ADMIN_ACTIONS = [{ from: 'INFORME_LLIURAT', to: 'TANCAT', label: 'Tancar' }]

export default function AdminPage() {
  return (
    <section>
      <h2>Tots els encarrecs</h2>
      {/* Nomes l'admin veu el formulari. Igualment, el servidor ho torna a comprovar (403, amenaca E06). */}
      <EngagementsView canAssignAuditors statusActions={ADMIN_ACTIONS} />
    </section>
  )
}