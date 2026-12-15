import { useEffect, useState } from 'react';
import { api } from './api.js';
import Notice from './Notice.jsx';

function formatTime(value) {
  return value ? new Date(value).toLocaleString() : '';
}

export default function Tickets() {
  const [tickets, setTickets] = useState([]);
  const [customers, setCustomers] = useState([]);
  const [customerId, setCustomerId] = useState('');
  const [description, setDescription] = useState('');
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);

  async function refresh() {
    try {
      const [t, c] = await Promise.all([api.listTickets(), api.listCustomers()]);
      setTickets(t);
      setCustomers(c);
      if (!customerId && c.length > 0) setCustomerId(c[0].id);
    } catch (e) {
      setNotice({ kind: 'error', text: `Could not load tickets: ${e.message}` });
    }
  }

  useEffect(() => {
    refresh();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  async function run(action, successText) {
    setBusy(true);
    setNotice(null);
    try {
      const result = await action();
      setNotice({ kind: 'ok', text: successText(result) });
    } catch (e) {
      setNotice({ kind: 'error', text: e.message });
    } finally {
      setBusy(false);
      await refresh();
    }
  }

  function create(event) {
    event.preventDefault();
    run(
      () => api.createTicket({ customerId, description }),
      (t) => {
        setDescription('');
        return `Created ticket #${t.id} and queued it for ${t.city}, ${t.state}.`;
      },
    );
  }

  function assign(ticket) {
    run(
      () => api.assignTicket(ticket.id),
      (r) => r.message,
    );
  }

  function complete(ticket) {
    run(
      () => api.completeTicket(ticket.id),
      (r) => `Ticket #${r.ticketId} completed; expert ${r.expertId ?? '(none)'} is available again.`,
    );
  }

  return (
    <section aria-labelledby="tickets-heading">
      <h2 id="tickets-heading">Tickets</h2>

      <form className="form" onSubmit={create}>
        <h3>Create a ticket</h3>
        {customers.length === 0 ? (
          <p className="muted">Register a customer first (Customers tab).</p>
        ) : (
          <div className="grid">
            <label>
              Customer
              <select value={customerId} onChange={(e) => setCustomerId(e.target.value)} required>
                {customers.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name} ({c.id}) - {c.city}, {c.state}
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
                maxLength={2000}
                rows={3}
              />
            </label>
          </div>
        )}
        <div className="actions">
          <button type="submit" disabled={busy || customers.length === 0}>
            Create ticket
          </button>
        </div>
        <Notice notice={notice} />
      </form>

      <h3>Tickets ({tickets.length})</h3>
      {tickets.length === 0 ? (
        <p className="muted">No tickets yet.</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>#</th>
              <th>Customer</th>
              <th>Location</th>
              <th>Description</th>
              <th>Status</th>
              <th>Expert</th>
              <th>Created</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            {tickets.map((t) => (
              <tr key={t.id}>
                <td>{t.id}</td>
                <td>
                  {t.customerName} <code>{t.customerId}</code>
                </td>
                <td>
                  {t.city}, {t.state}
                </td>
                <td className="description">{t.description}</td>
                <td>
                  <span className={`badge ${t.status.toLowerCase()}`}>{t.status}</span>
                </td>
                <td>{t.expertName ? `${t.expertName} (${t.expertId})` : ''}</td>
                <td className="nowrap">{formatTime(t.createdAt)}</td>
                <td className="nowrap">
                  {t.status === 'QUEUED' && (
                    <button type="button" className="small" onClick={() => assign(t)} disabled={busy}>
                      Assign
                    </button>
                  )}
                  {t.status === 'ASSIGNED' && (
                    <button type="button" className="small" onClick={() => complete(t)} disabled={busy}>
                      Complete
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
