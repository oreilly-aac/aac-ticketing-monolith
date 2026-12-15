import { Fragment, useEffect, useState } from 'react';
import { api } from './api.js';
import Notice from './Notice.jsx';

const KINDS = [
  { value: 'RATING', label: 'Rating (1-5)' },
  { value: 'TEXT', label: 'Free text' },
];

const EMPTY_QUESTION = { prompt: '', kind: 'RATING' };
const EMPTY = { name: '', questions: [{ ...EMPTY_QUESTION }] };

function formatTime(value) {
  return value ? new Date(value).toLocaleString() : '';
}

export default function Surveys() {
  const [templates, setTemplates] = useState([]);
  const [surveys, setSurveys] = useState([]);
  const [form, setForm] = useState(EMPTY);
  const [editingId, setEditingId] = useState(null);
  const [expandedId, setExpandedId] = useState(null);
  const [notice, setNotice] = useState(null);
  const [busy, setBusy] = useState(false);

  async function refresh() {
    try {
      const [t, s] = await Promise.all([api.listSurveyTemplates(), api.listSurveys()]);
      setTemplates(t);
      setSurveys(s);
    } catch (e) {
      setNotice({ kind: 'error', text: `Could not load surveys: ${e.message}` });
    }
  }

  useEffect(() => {
    refresh();
  }, []);

  function updateQuestion(index, field) {
    return (event) => {
      const questions = form.questions.map((q, i) => (i === index ? { ...q, [field]: event.target.value } : q));
      setForm({ ...form, questions });
    };
  }

  function addQuestion() {
    setForm({ ...form, questions: [...form.questions, { ...EMPTY_QUESTION }] });
  }

  function removeQuestion(index) {
    if (form.questions.length === 1) return;
    setForm({ ...form, questions: form.questions.filter((_, i) => i !== index) });
  }

  function moveQuestion(index, delta) {
    const target = index + delta;
    if (target < 0 || target >= form.questions.length) return;
    const questions = [...form.questions];
    [questions[index], questions[target]] = [questions[target], questions[index]];
    setForm({ ...form, questions });
  }

  function startEdit(template) {
    setEditingId(template.id);
    setForm({
      name: template.name,
      questions: template.questions.map((q) => ({ prompt: q.prompt, kind: q.kind })),
    });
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
        const updated = await api.updateSurveyTemplate(editingId, form);
        setNotice({ kind: 'ok', text: `Updated template "${updated.name}" (${updated.questions.length} questions).` });
      } else {
        const created = await api.createSurveyTemplate(form);
        setNotice({ kind: 'ok', text: `Created template "${created.name}" (${created.questions.length} questions).` });
      }
      cancelEdit();
      await refresh();
    } catch (e) {
      setNotice({ kind: 'error', text: e.message });
    } finally {
      setBusy(false);
    }
  }

  async function makeDefault(template) {
    setBusy(true);
    setNotice(null);
    try {
      const updated = await api.makeDefaultSurveyTemplate(template.id);
      setNotice({ kind: 'ok', text: `"${updated.name}" is now sent when a ticket is completed.` });
    } catch (e) {
      setNotice({ kind: 'error', text: e.message });
    } finally {
      setBusy(false);
      await refresh();
    }
  }

  const surveyLink = (token) => `${window.location.origin}/survey/${token}`;

  return (
    <section aria-labelledby="surveys-heading">
      <h2 id="surveys-heading">Surveys</h2>

      <form className="form" onSubmit={submit}>
        <h3>{editingId ? `Edit template ${editingId}` : 'Create a survey template'}</h3>
        <div className="grid">
          <label className="wide">
            Template name
            <input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required maxLength={120} />
          </label>
        </div>
        <h4>Questions</h4>
        <ol className="questions">
          {form.questions.map((q, i) => (
            // Questions have no identity until saved; their position is the only stable key while editing.
            // eslint-disable-next-line react/no-array-index-key
            <li key={i} className="question-row">
              <label className="prompt">
                Question {i + 1}
                <input value={q.prompt} onChange={updateQuestion(i, 'prompt')} required maxLength={500} />
              </label>
              <label>
                Answer type
                <select value={q.kind} onChange={updateQuestion(i, 'kind')}>
                  {KINDS.map((k) => (
                    <option key={k.value} value={k.value}>
                      {k.label}
                    </option>
                  ))}
                </select>
              </label>
              <div className="question-tools">
                <button type="button" className="small secondary" onClick={() => moveQuestion(i, -1)} disabled={busy || i === 0} aria-label={`Move question ${i + 1} up`}>
                  Up
                </button>
                <button type="button" className="small secondary" onClick={() => moveQuestion(i, 1)} disabled={busy || i === form.questions.length - 1} aria-label={`Move question ${i + 1} down`}>
                  Down
                </button>
                <button type="button" className="small secondary" onClick={() => removeQuestion(i)} disabled={busy || form.questions.length === 1} aria-label={`Remove question ${i + 1}`}>
                  Remove
                </button>
              </div>
            </li>
          ))}
        </ol>
        <div className="actions">
          <button type="button" className="secondary" onClick={addQuestion} disabled={busy || form.questions.length >= 50}>
            Add question
          </button>
          <button type="submit" disabled={busy}>
            {editingId ? 'Save template' : 'Create template'}
          </button>
          {editingId && (
            <button type="button" className="secondary" onClick={cancelEdit} disabled={busy}>
              Cancel
            </button>
          )}
        </div>
        <Notice notice={notice} />
      </form>

      <h3>Survey templates ({templates.length})</h3>
      <p className="muted">
        The default template is emailed to the customer when a ticket is completed. Editing a template does not
        change surveys that were already sent.
      </p>
      {templates.length === 0 ? (
        <p className="muted">No templates yet. Create one above.</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>ID</th>
              <th>Name</th>
              <th>Questions</th>
              <th>Default</th>
              <th>Updated</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            {templates.map((t) => (
              <tr key={t.id}>
                <td>{t.id}</td>
                <td>{t.name}</td>
                <td>
                  <ol className="compact">
                    {t.questions.map((q) => (
                      <li key={q.id}>
                        {q.prompt} <span className="muted">({q.kind === 'RATING' ? '1-5' : 'text'})</span>
                      </li>
                    ))}
                  </ol>
                </td>
                <td>{t.isDefault && <span className="badge default">DEFAULT</span>}</td>
                <td className="nowrap">{formatTime(t.updatedAt)}</td>
                <td className="nowrap">
                  <button type="button" className="small" onClick={() => startEdit(t)} disabled={busy}>
                    Edit
                  </button>{' '}
                  {!t.isDefault && (
                    <button type="button" className="small secondary" onClick={() => makeDefault(t)} disabled={busy}>
                      Make default
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}

      <h3>Surveys sent ({surveys.length})</h3>
      {surveys.length === 0 ? (
        <p className="muted">No surveys yet. Complete a ticket (Tickets tab) to send one.</p>
      ) : (
        <table>
          <thead>
            <tr>
              <th>#</th>
              <th>Ticket</th>
              <th>Customer</th>
              <th>Template</th>
              <th>Status</th>
              <th>Sent</th>
              <th>Submitted</th>
              <th></th>
            </tr>
          </thead>
          <tbody>
            {surveys.map((s) => (
              <Fragment key={s.id}>
                <tr>
                  <td>{s.id}</td>
                  <td>{s.ticketId}</td>
                  <td>
                    {s.customerName}
                    <br />
                    <span className="muted">{s.customerEmail}</span>
                  </td>
                  <td>{s.templateName}</td>
                  <td>
                    <span className={`badge ${s.status.toLowerCase()}`}>{s.status}</span>
                  </td>
                  <td className="nowrap">{formatTime(s.sentAt)}</td>
                  <td className="nowrap">{formatTime(s.submittedAt)}</td>
                  <td className="nowrap">
                    {s.status === 'SUBMITTED' ? (
                      <button
                        type="button"
                        className="small secondary"
                        onClick={() => setExpandedId(expandedId === s.id ? null : s.id)}
                        aria-expanded={expandedId === s.id}
                      >
                        {expandedId === s.id ? 'Hide answers' : 'Show answers'}
                      </button>
                    ) : (
                      <a className="small-link" href={surveyLink(s.token)} target="_blank" rel="noreferrer">
                        Open survey link
                      </a>
                    )}
                  </td>
                </tr>
                {expandedId === s.id && (
                  <tr className="answers-row">
                    <td colSpan={8}>
                      <ol className="compact">
                        {s.answers.map((a) => (
                          <li key={a.questionId}>
                            {a.prompt}{' '}
                            <strong>{a.kind === 'RATING' ? `${a.rating} / 5` : a.comment || <span className="muted">(no comment)</span>}</strong>
                          </li>
                        ))}
                      </ol>
                    </td>
                  </tr>
                )}
              </Fragment>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
