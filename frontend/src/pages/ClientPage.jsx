import EngagementsView from '../components/EngagementsView.jsx'

export default function ClientPage() {
  return (
    <section>
      <h2>Els meus encarrecs</h2>
      <button disabled>Demanar auditoria</button>
      <EngagementsView />
    </section>
  )
}