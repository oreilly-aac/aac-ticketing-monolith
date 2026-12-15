import { useEffect, useState } from 'react';
import { api } from './api.js';
import Notice from './Notice.jsx';

const EMPTY = { name: '', city: '', state: '', email: '' };

export default function Customers() {
  const [customers, setCustomers] = useState([]);
  const [form, setForm] = useState(EMPTY);
  const [editingId, setEditingId] = useState(null);
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);

  async function refresh() {
    try {
      setCustomers(await api.listCustomers());
    } catch (e) {
      setNotice({ kind: 'error', text: `Could not load customers: ${e.message}` });
    }
  }

  useEffect(() => {
    refresh();
  }, []);

  function update(field) {
    return (event) => setForm({ ...form, [field]: event.target.value });
  }

  function startEdit(customer) {
    setEditingId(customer.id);
    setForm({ name: customer.name, city: customer.city, state: customer.state, email: customer.email });
    setNotice(null);
  }

  function cancelEdit() {
    setEditingId(null);
    setForm(EMPTY);
  }

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setNotice(null);
    try {
      if (editingId) {
        const updated = await api.updateCustomer(editingId, form);
        setNotice({ kind: 'ok', text: `Updated profile for ${updated.name} (${updated.id}).` });
      } else {
        const created = await api.registerCustomer(form);
        setNotice({ kind: 'ok', text: `Registered ${created.name} with customer ID ${created.id}.` });
      }
      cancelEdit();
      await refresh();
    } catch (e) {
      setNotice({ kind: 'error', text: e.message });
    } finally {
      setBusy(false);
    }
  }

  return (
    <section aria-labelledby="customers-heading">
      <h2 id="customers-heading">Customers</h2>

      <form className="form" onSubmit={submit}>
        <h3>{editingId ? `Update profile ${editingId}` : 'Register a customer'}</h3>
        <div className="grid">
          <label>
            Name
            <input value={form.name} onChange={update('name')} required maxLength={120} />
          </label>
          <label>
            Email
            <input type="email" value={form.email} onChange={update('email')} required maxLength={200} />
          </label>
          <label>
            City
            <input value={form.city} onChange={update('city')} required maxLength={80} />
          </label>
          <label>
            State
            <input value={form.state} onChange={update('state')} required maxLength={40} placeholder="TX" />
          </label>
        </div>
        <div className="actions">
          <button type="submit" disabled={busy}>
            {editingId ? 'Save profile' : 'Register'}
          </button>
          {editingId && (
            <button type="button" className="secondary" onClick={cancelEdit} disabled={busy}>
              Cancel
            </button>
          )}
        </div>
        <Notice notice={notice} />
      </form>

      <h3>Registered customers ({customers.length})</h3>
      {customers.length === 0 ? (
        <p className="muted">No customers yet. Register one above.</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>Customer ID</th>
              <th>Name</th>
              <th>Location</th>
              <th>Email</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            {customers.map((c) => (
              <tr key={c.id}>
                <td>
                  <code>{c.id}</code>
                </td>
                <td>{c.name}</td>
                <td>
                  {c.city}, {c.state}
                </td>
                <td>{c.email}</td>
                <td>
                  <button type="button" className="small" onClick={() => startEdit(c)}>
                    Edit
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
