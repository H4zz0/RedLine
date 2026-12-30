import EngagementsView from '../components/EngagementsView.jsx'

// Canvis d'estat que pot fer l'auditor assignat (taula de transicions del contracte).
const AUDITOR_ACTIONS = [
  { from: 'ABAST_ACORDAT', to: 'EN_EXECUCIO', label: 'Començar' },
  { from: 'EN_EXECUCIO', to: 'INFORME_LLIURAT', label: 'Lliurar informe' },
]

export default function AuditorPage() {
  return (
    <section>
      <h2>Encarrecs assignats</h2>
      {/* Nomes l'auditor veu el formulari. Igualment, el servidor ho torna a comprovar (403). */}
      <EngagementsView canAddVulnerabilities statusActions={AUDITOR_ACTIONS} uploadKinds={['EVIDENCIA', 'INFORME']} />
    </section>
  )
}