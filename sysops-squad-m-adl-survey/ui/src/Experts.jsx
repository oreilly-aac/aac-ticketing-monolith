import { useEffect, useState } from 'react';
import { api } from './api.js';
import Notice from './Notice.jsx';

export default function Experts() {
  const [experts, setExperts] = useState([]);
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);

  async function refresh() {
    try {
      setExperts(await api.listExperts());
    } catch (e) {
      setNotice({ kind: 'error', text: `Could not load experts: ${e.message}` });
    }
  }

  useEffect(() => {
    refresh();
  }, []);

  async function setStatus(expert, status) {
    setBusy(true);
    setNotice(null);
    try {
      const updated = await api.updateExpertStatus(expert.id, status);
      setNotice({ kind: 'ok', text: `${updated.name} is now ${updated.status}.` });
    } catch (e) {
      setNotice({ kind: 'error', text: e.message });
    } finally {
      setBusy(false);
      await refresh();
    }
  }

  return (
    <section aria-labelledby="experts-heading">
      <h2 id="experts-heading">Experts</h2>
      <Notice notice={notice} />
      {experts.length === 0 ? (
        <p className="muted">No experts found.</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>ID</th>
              <th>Name</th>
              <th>Email</th>
              <th>Location</th>
              <th>Status</th>
              <th>Update status</th>
            </tr>
          </thead>
          <tbody>
            {experts.map((e) => (
              <tr key={e.id}>
                <td>{e.id}</td>
                <td>{e.name}</td>
                <td>{e.email}</td>
                <td>
                  {e.city}, {e.state}
                </td>
                <td>
                  <span className={`badge ${e.status.toLowerCase()}`}>{e.status}</span>
                </td>
                <td className="nowrap">
                  <button
                    type="button"
                    className="small"
                    onClick={() => setStatus(e, 'AVAILABLE')}
                    disabled={busy || e.status === 'AVAILABLE'}
                  >
                    Available
                  </button>{' '}
                  <button
                    type="button"
                    className="small secondary"
                    onClick={() => setStatus(e, 'ASSIGNED')}
                    disabled={busy || e.status === 'ASSIGNED'}
                  >
                    Assigned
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
