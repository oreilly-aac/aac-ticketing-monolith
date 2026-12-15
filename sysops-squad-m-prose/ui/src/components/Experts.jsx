import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'

const STATUSES = ['AVAILABLE', 'ASSIGNED']

export default function Experts() {
  const [experts, setExperts] = useState([])
  const [error, setError] = useState(null)
  const [notice, setNotice] = useState(null)
  const [busy, setBusy] = useState(false)

  const load = useCallback(async () => {
    try {
      setExperts(await api.experts.list())
    } catch (e) {
      setError(e.message)
    }
  }, [])

  useEffect(() => {
    load()
  }, [load])

  async function updateStatus(expert, status) {
    if (status === expert.status) return
    setBusy(true)
    setError(null)
    setNotice(null)
    try {
      const updated = await api.experts.updateStatus(expert.id, status)
      setNotice(`${updated.name} is now ${updated.status}.`)
      await load()
    } catch (e) {
      setError(e.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="panel">
      <div className="panel-header">
        <h2>Experts</h2>
        <button className="small" type="button" onClick={load}>Refresh</button>
      </div>
      {error && <div className="error" role="alert">{error}</div>}
      {notice && <p className="notice">{notice}</p>}
      {experts.length === 0 ? (
        <p className="empty">No experts found.</p>
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Expert ID</th>
                <th>Name</th>
                <th>Email</th>
                <th>Location</th>
                <th>Status</th>
                <th>Update status</th>
              </tr>
            </thead>
            <tbody>
              {experts.map((x) => (
                <tr key={x.id}>
                  <td>{x.id}</td>
                  <td>{x.name}</td>
                  <td>{x.email}</td>
                  <td>{x.city}, {x.state}</td>
                  <td><span className={`badge ${x.status.toLowerCase()}`}>{x.status}</span></td>
                  <td>
                    <select
                      value={x.status}
                      disabled={busy}
                      aria-label={`Status of ${x.name}`}
                      onChange={(e) => updateStatus(x, e.target.value)}
                    >
                      {STATUSES.map((s) => (
                        <option key={s} value={s}>{s}</option>
                      ))}
                    </select>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}
