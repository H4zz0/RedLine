import { useEffect, useState } from 'react'
import { getFiles, uploadFile, fileDownloadUrl } from '../api.js'

const KIND_LABELS = { AUTORITZACIO: 'Autoritzacio', EVIDENCIA: 'Evidencia', INFORME: 'Informe' }
// Nomes per comoditat del selector de fitxers. Qui valida de veritat el tipus es el servidor.
const KIND_ACCEPT = { AUTORITZACIO: '.pdf', EVIDENCIA: '.pdf,.png,.jpg,.jpeg,.txt', INFORME: '.pdf' }

function formatSize(bytes) {
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return Math.round(bytes / 1024) + ' KB'
  return (bytes / (1024 * 1024)).toFixed(1) + ' MB'
}

export default function FilesSection({ engagementId, uploadKinds }) {
  const [files, setFiles] = useState([])
  const [kind, setKind] = useState(uploadKinds[0] || '')
  const [file, setFile] = useState(null)
  // Quan canvia, el camp de fitxer es buida.
  const [inputKey, setInputKey] = useState(0)
  const [error, setError] = useState('')
  const [sending, setSending] = useState(false)

  useEffect(() => {
    getFiles(engagementId)
      .then(setFiles)
      .catch((err) => setError(err.message))
  }, [engagementId])

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    if (!file) {
      setError('Tria un fitxer.')
      return
    }
    setSending(true)
    try {
      const created = await uploadFile(engagementId, kind, file)
      setFiles([...files, created])
      setFile(null)
      setInputKey(inputKey + 1)
    } catch (err) {
      setError(err.message)
    } finally {
      setSending(false)
    }
  }

  return (
    <div>
      <h4>Fitxers</h4>
      {files.length === 0 ? (
        <p>Encara no hi ha fitxers.</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>Tipus</th>
              <th>Nom</th>
              <th>Mida</th>
              <th>Data</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            {files.map((f) => (
              <tr key={f.id}>
                <td>{KIND_LABELS[f.kind] || f.kind}</td>
                {/* El nom el posa l'usuari: es mostra sempre com a text, mai com a HTML. */}
                <td>{f.originalName}</td>
                <td>{formatSize(f.sizeBytes)}</td>
                <td>{new Date(f.createdAt).toLocaleString('ca-ES')}</td>
                <td>
                  <a href={fileDownloadUrl(f.id)}>Baixar</a>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      {uploadKinds.length > 0 && (
        <form className="inline-form" onSubmit={handleSubmit}>
          <label>
            Tipus
            <select value={kind} onChange={(e) => setKind(e.target.value)}>
              {uploadKinds.map((k) => (
                <option key={k} value={k}>
                  {KIND_LABELS[k]}
                </option>
              ))}
            </select>
          </label>
          <label>
            Fitxer
            <input
              key={inputKey}
              type="file"
              accept={KIND_ACCEPT[kind]}
              onChange={(e) => setFile(e.target.files[0] || null)}
              required
            />
          </label>
          <button type="submit" disabled={sending}>
            Pujar
          </button>
        </form>
      )}
      {error && <p role="alert">{error}</p>}
    </div>
  )
}