import { useEffect, useState } from 'react';
import { api } from './api.js';
import Notice from './Notice.jsx';

const RATINGS = [1, 2, 3, 4, 5];

/** The page a customer lands on from the emailed survey link (/survey/<token>). */
export default function SurveyForm({ token }) {
  const [survey, setSurvey] = useState(null);
  const [answers, setAnswers] = useState({});
  const [notice, setNotice] = useState(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    let cancelled = false;
    api
      .openSurvey(token)
      .then((s) => {
        if (!cancelled) setSurvey(s);
      })
      .catch((e) => {
        if (!cancelled) {
          setNotice({
            kind: 'error',
            text: e.status === 404 ? 'This survey link is not valid.' : `Could not load the survey: ${e.message}`,
          });
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });
    return () => {
      cancelled = true;
    };
  }, [token]);

  function setAnswer(questionId, value) {
    setAnswers({ ...answers, [questionId]: value });
  }

  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setNotice(null);
    try {
      const payload = survey.questions.map((q) =>
        q.kind === 'RATING'
          ? { questionId: q.id, rating: Number(answers[q.id]) }
          : { questionId: q.id, comment: answers[q.id] || '' },
      );
      const result = await api.submitSurvey(token, payload);
      setSurvey({ ...survey, status: result.status, submittedAt: result.submittedAt });
      setNotice({ kind: 'ok', text: 'Thank you! Your answers have been recorded.' });
    } catch (e) {
      setNotice({ kind: 'error', text: e.message });
    } finally {
      setBusy(false);
    }
  }

  if (loading) {
    return (
      <section aria-labelledby="survey-heading">
        <h2 id="survey-heading">Customer satisfaction survey</h2>
        <p className="muted">Loading your survey...</p>
      </section>
    );
  }

  if (!survey) {
    return (
      <section aria-labelledby="survey-heading">
        <h2 id="survey-heading">Customer satisfaction survey</h2>
        <Notice notice={notice} />
      </section>
    );
  }

  const submitted = survey.status === 'SUBMITTED';
  const complete = survey.questions.every((q) => q.kind !== 'RATING' || answers[q.id]);

  return (
    <section aria-labelledby="survey-heading">
      <h2 id="survey-heading">{survey.templateName}</h2>
      <p className="muted">
        Ticket #{survey.ticketId} for {survey.customerName}
      </p>

      {submitted ? (
        <div className="form">
          <Notice notice={notice || { kind: 'ok', text: 'This survey has already been submitted. Thank you!' }} />
        </div>
      ) : (
        <form className="form" onSubmit={submit}>
          <h3>Hello {survey.customerName}, how did we do?</h3>
          <ol className="questions">
            {survey.questions.map((q) => (
              <li key={q.id} className="survey-question">
                {q.kind === 'RATING' ? (
                  <fieldset className="rating" disabled={busy}>
                    <legend>{q.prompt}</legend>
                    <div className="rating-scale" role="radiogroup" aria-label={q.prompt}>
                      <span className="muted">Poor</span>
                      {RATINGS.map((value) => (
                        <label key={value} className={`rating-option ${Number(answers[q.id]) === value ? 'selected' : ''}`}>
                          <input
                            type="radio"
                            name={`question-${q.id}`}
                            value={value}
                            checked={Number(answers[q.id]) === value}
                            onChange={() => setAnswer(q.id, value)}
                            required
                          />
                          {value}
                        </label>
                      ))}
                      <span className="muted">Excellent</span>
                    </div>
                  </fieldset>
                ) : (
                  <label>
                    {q.prompt}
                    <textarea
                      value={answers[q.id] || ''}
                      onChange={(e) => setAnswer(q.id, e.target.value)}
                      maxLength={2000}
                      rows={3}
                      disabled={busy}
                    />
                  </label>
                )}
              </li>
            ))}
          </ol>
          <div className="actions">
            <button type="submit" disabled={busy || !complete}>
              Submit survey
            </button>
          </div>
          <Notice notice={notice} />
        </form>
      )}
    </section>
  );
}
