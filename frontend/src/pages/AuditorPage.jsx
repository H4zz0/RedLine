import EngagementsView from '../components/EngagementsView.jsx'

export default function AuditorPage() {
  return (
    <section>
      <h2>Encarrecs assignats</h2>
      {/* Nomes l'auditor veu el formulari. Igualment, el servidor ho torna a comprovar (403). */}
      <EngagementsView canAddVulnerabilities />
    </section>
  )
}