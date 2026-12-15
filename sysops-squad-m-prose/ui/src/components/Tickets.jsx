import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'

function StatusBadge({ status }) {
  return <span className={`badge ${status.toLowerCase()}`}>{status}</span>
}

function formatTime(value) {
  return value ? new Date(value).toLocaleString() : ''
}

export default function Tickets() {
  const [tickets, setTickets] = useState([])
  const [customers, setCustomers] = useState([])
  const [customerId, setCustomerId] = useState('')
  const [description, setDescription] = useState('')
  const [error, setError] = useState(null)
  const [notice, setNotice] = useState(null)
  const [busy, setBusy] = useState(false)

  const load = useCallback(async () => {
    try {
      const [ticketList, customerList] = await Promise.all([api.tickets.list(), api.customers.list()])
      setTickets(ticketList)
      setCustomers(customerList)
    } catch (e) {
      setError(e.message)
    }
  }, [])

  useEffect(() => {
    load()
  }, [load])

  async function run(action, successMessage) {
    setBusy(true)
    setError(null)
    setNotice(null)
    try {
      const result = await action()
      setNotice(successMessage(result))
      await load()
      return true
    } catch (e) {
      setError(e.message)
      return false
    } finally {
      setBusy(false)
    }
  }

  async function create(event) {
    event.preventDefault()
    const ok = await run(
      () => api.tickets.create({ customerId, description }),
      (t) => `Ticket #${t.id} created and queued for ${t.location}.`,
    )
    if (ok) setDescription('')
  }

  function assign(ticket) {
    run(
      () => api.tickets.assign(ticket.id),
      (t) => `Ticket #${t.id} assigned to ${t.expertName}. Customer notified and ticket routed to the expert.`,
    )
  }

  function complete(ticket) {
    run(
      () => api.tickets.complete(ticket.id),
      (t) => `Ticket #${t.id} completed. ${t.expertName} is available again.`,
    )
  }

  const queued = tickets.filter((t) => t.status === 'QUEUED').length

  return (
    <>
      <section className="panel">
        <h2>Create a ticket</h2>
        <form className="form" onSubmit={create}>
          <label>
            Customer
            <select value={customerId} onChange={(e) => setCustomerId(e.target.value)} required>
              <option value="">Select a customer</option>
              {customers.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name} ({c.id}) in {c.city}, {c.state}
                </option>
              ))}
            </select>
          </label>
          <label className="wide">
            Problem description
            <textarea
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              required
              maxLength={4000}
              placeholder="Describe the problem"
            />
          </label>
          <div className="actions wide">
            <button className="primary" type="submit" disabled={busy || customers.length === 0}>
              Create ticket
            </button>
            {customers.length === 0 && <span className="muted">Register a customer first.</span>}
          </div>
        </form>
        {error && <div className="error" role="alert">{error}</div>}
        {notice && <p className="notice">{notice}</p>}
      </section>

      <section className="panel">
        <div className="panel-header">
          <h2>Tickets <span className="muted">({queued} queued)</span></h2>
          <button className="small" type="button" onClick={load}>Refresh</button>
        </div>
        {tickets.length === 0 ? (
          <p className="empty">No tickets yet.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>#</th>
                  <th>Customer</th>
                  <th>Location</th>
                  <th>Problem</th>
                  <th>Status</th>
                  <th>Expert</th>
                  <th>Created</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {tickets.map((t) => (
                  <tr key={t.id}>
                    <td>{t.id}</td>
                    <td>{t.customerName} <code>{t.customerId}</code></td>
                    <td>{t.location}</td>
                    <td>{t.description}</td>
                    <td><StatusBadge status={t.status} /></td>
                    <td>{t.expertName || <span className="muted">unassigned</span>}</td>
                    <td className="muted">{formatTime(t.createdAt)}</td>
                    <td>
                      <div className="actions">
                        {t.status === 'QUEUED' && (
                          <button className="small primary" type="button" disabled={busy} onClick={() => assign(t)}>
                            Assign
                          </button>
                        )}
                        {t.status === 'ASSIGNED' && (
                          <button className="small primary" type="button" disabled={busy} onClick={() => complete(t)}>
                            Complete
                          </button>
                        )}
                        {t.status === 'COMPLETED' && <span className="muted">{formatTime(t.completedAt)}</span>}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </>
  )
}
