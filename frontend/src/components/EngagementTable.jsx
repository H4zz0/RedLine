export default function EngagementTable({ engagements, onSelect }) {
  if (engagements.length === 0) {
    return <p>No hi ha cap encarrec.</p>
  }

  return (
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
          <th></th>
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
            <td>
              <button onClick={() => onSelect(e)}>Veure</button>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}