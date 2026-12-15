import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'

const EMPTY = { name: '', city: '', state: '', email: '' }

export default function Customers() {
  const [customers, setCustomers] = useState([])
  const [form, setForm] = useState(EMPTY)
  const [editingId, setEditingId] = useState(null)
  const [error, setError] = useState(null)
  const [notice, setNotice] = useState(null)
  const [busy, setBusy] = useState(false)

  const load = useCallback(async () => {
    try {
      setCustomers(await api.customers.list())
    } catch (e) {
      setError(e.message)
    }
  }, [])

  useEffect(() => {
    load()
  }, [load])

  function set(field) {
    return (event) => setForm({ ...form, [field]: event.target.value })
  }

  function startEdit(customer) {
    setEditingId(customer.id)
    setForm({ name: customer.name, city: customer.city, state: customer.state, email: customer.email })
    setNotice(null)
    setError(null)
  }

  function cancelEdit() {
    setEditingId(null)
    setForm(EMPTY)
  }

  async function submit(event) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    setNotice(null)
    try {
      if (editingId) {
        const updated = await api.customers.update(editingId, form)
        setNotice(`Profile updated for ${updated.name} (${updated.id}).`)
      } else {
        const created = await api.customers.register(form)
        setNotice(`Registered ${created.name} with customer ID ${created.id}.`)
      }
      cancelEdit()
      await load()
    } catch (e) {
      setError(e.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      <section className="panel">
        <h2>{editingId ? `Update profile ${editingId}` : 'Register a customer'}</h2>
        <form className="form" onSubmit={submit}>
          <label>
            Name
            <input value={form.name} onChange={set('name')} required maxLength={200} />
          </label>
          <label>
            City
            <input value={form.city} onChange={set('city')} required maxLength={100} placeholder="Atlanta" />
          </label>
          <label>
            State
            <input value={form.state} onChange={set('state')} required maxLength={50} placeholder="GA" />
          </label>
          <label>
            Email
            <input type="email" value={form.email} onChange={set('email')} required maxLength={254} />
          </label>
          <div className="actions wide">
            <button className="primary" type="submit" disabled={busy}>
              {editingId ? 'Update profile' : 'Register'}
            </button>
            {editingId && (
              <button className="secondary" type="button" onClick={cancelEdit} disabled={busy}>
                Cancel
              </button>
            )}
          </div>
        </form>
        {error && <div className="error" role="alert">{error}</div>}
        {notice && <p className="notice">{notice}</p>}
      </section>

      <section className="panel">
        <div className="panel-header">
          <h2>Customers</h2>
          <button className="small" type="button" onClick={load}>Refresh</button>
        </div>
        {customers.length === 0 ? (
          <p className="empty">No customers yet. Register one above.</p>
        ) : (
          <div className="table-wrap">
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
                    <td><code>{c.id}</code></td>
                    <td>{c.name}</td>
                    <td>{c.city}, {c.state}</td>
                    <td>{c.email}</td>
                    <td>
                      <button className="small" type="button" onClick={() => startEdit(c)}>Edit</button>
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
