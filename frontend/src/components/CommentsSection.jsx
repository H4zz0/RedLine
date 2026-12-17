import { useEffect, useState } from 'react'
import { getComments, createComment } from '../api.js'

export default function CommentsSection({ engagementId }) {
  const [comments, setComments] = useState([])
  const [body, setBody] = useState('')
  const [error, setError] = useState('')
  const [sending, setSending] = useState(false)

  useEffect(() => {
    getComments(engagementId)
      .then(setComments)
      .catch((err) => setError(err.message))
  }, [engagementId])

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')
    setSending(true)
    try {
      const created = await createComment(engagementId, body)
      setComments([...comments, created])
      setBody('')
    } catch (err) {
      setError(err.message)
    } finally {
      setSending(false)
    }
  }

  return (
    <div>
      <h4>Comentaris</h4>
      {comments.length === 0 && <p>Encara no hi ha comentaris.</p>}
      <ul className="comments">
        {comments.map((c) => (
          <li key={c.id}>
            <span className="comment-meta">
              {c.authorEmail} · {new Date(c.createdAt).toLocaleString('ca-ES')}
            </span>
            {/* E08: el text es mostra sempre com a text, mai com a HTML */}
            <p>{c.body}</p>
          </li>
        ))}
      </ul>
      <form className="inline-form" onSubmit={handleSubmit}>
        <label>
          Nou comentari
          <textarea value={body} onChange={(e) => setBody(e.target.value)} maxLength={2000} required />
        </label>
        <button type="submit" disabled={sending}>
          Enviar
        </button>
        {error && <p role="alert">{error}</p>}
      </form>
    </div>
  )
}