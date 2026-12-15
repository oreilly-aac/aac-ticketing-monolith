import { useEffect, useState } from 'react';
import Customers from './Customers.jsx';
import Tickets from './Tickets.jsx';
import Experts from './Experts.jsx';
import Surveys from './Surveys.jsx';
import SurveyForm from './SurveyForm.jsx';
import { applyTheme, initialTheme, queryTheme, saveTheme, serverTheme, storedTheme } from './theme.js';

const TABS = ['Customers', 'Tickets', 'Experts', 'Surveys'];

/** The token when this page load is a customer opening an emailed survey link (/survey/<token>). */
function surveyTokenFromPath() {
  const match = window.location.pathname.match(/^\/survey\/([^/]+)\/?$/);
  return match ? decodeURIComponent(match[1]) : null;
}

export default function App() {
  const [tab, setTab] = useState('Tickets');
  const [theme, setTheme] = useState(initialTheme);
  const surveyToken = surveyTokenFromPath();

  // Fall back to the deployment default (Helm ui.theme) when neither the URL nor the user chose one.
  useEffect(() => {
    if (queryTheme() || storedTheme()) return;
    let cancelled = false;
    serverTheme().then((value) => {
      if (value && !cancelled) setTheme(value);
    });
    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    applyTheme(theme);
  }, [theme]);

  function toggleTheme() {
    const next = theme === 'dark' ? 'light' : 'dark';
    saveTheme(next);
    setTheme(next);
  }

  return (
    <div className="app">
      <header className="header">
        <h1>Sysops Squad M</h1>
        <button
          type="button"
          className="theme-toggle"
          onClick={toggleTheme}
          aria-label={`Switch to ${theme === 'dark' ? 'light' : 'dark'} theme`}
          title={`Switch to ${theme === 'dark' ? 'light' : 'dark'} theme`}
        >
          {theme === 'dark' ? 'Light theme' : 'Dark theme'}
        </button>
      </header>

      {surveyToken ? (
        <main className="content">
          <SurveyForm token={surveyToken} />
        </main>
      ) : (
        <>
          <nav className="tabs" role="tablist" aria-label="Sections">
            {TABS.map((name) => (
              <button
                key={name}
                type="button"
                role="tab"
                aria-selected={tab === name}
                className={tab === name ? 'tab active' : 'tab'}
                onClick={() => setTab(name)}
              >
                {name}
              </button>
            ))}
          </nav>

          <main className="content">
            {tab === 'Customers' && <Customers />}
            {tab === 'Tickets' && <Tickets />}
            {tab === 'Experts' && <Experts />}
            {tab === 'Surveys' && <Surveys />}
          </main>
        </>
      )}

      <footer className="footer">Penultimate Electronics support</footer>
    </div>
  );
}
