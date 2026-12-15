import { useEffect, useState } from 'react'
import Customers from './components/Customers.jsx'
import Tickets from './components/Tickets.jsx'
import Experts from './components/Experts.jsx'
import { applyTheme, persistTheme, resolveInitialTheme } from './theme.js'

const TABS = ['Customers', 'Tickets', 'Experts']

export default function App() {
  const [tab, setTab] = useState('Customers')
  const [theme, setTheme] = useState(resolveInitialTheme)

  useEffect(() => {
    applyTheme(theme)
  }, [theme])

  function toggleTheme() {
    const next = theme === 'dark' ? 'light' : 'dark'
    persistTheme(next)
    setTheme(next)
  }

  return (
    <div className="app">
      <header className="header">
        <div>
          <h1>Sysops Squad M</h1>
          <p className="tagline">Penultimate Electronics trouble tickets</p>
        </div>
        <button
          type="button"
          className="theme-toggle"
          onClick={toggleTheme}
          aria-label={`Switch to ${theme === 'dark' ? 'light' : 'dark'} theme`}
          title={`Switch to ${theme === 'dark' ? 'light' : 'dark'} theme`}
        >
          {theme === 'dark' ? 'Light' : 'Dark'} theme
        </button>
      </header>

      <nav className="tabs" role="tablist" aria-label="Areas">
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

      <main className="content" role="tabpanel">
        {tab === 'Customers' && <Customers />}
        {tab === 'Tickets' && <Tickets />}
        {tab === 'Experts' && <Experts />}
      </main>
    </div>
  )
}
