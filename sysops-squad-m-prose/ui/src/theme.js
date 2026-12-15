// Theme resolution order (highest priority first):
//   1. ?theme=light|dark on the URL, for this page load only
//   2. the choice stored in localStorage by the header toggle
//   3. the deployment default from /config.js (Helm value ui.theme)
//   4. dark

const STORAGE_KEY = 'sysops.theme'

function valid(theme) {
  return theme === 'light' || theme === 'dark' ? theme : null
}

export function serverTheme() {
  return valid(window.SYSOPS_CONFIG && window.SYSOPS_CONFIG.theme) || 'dark'
}

export function resolveInitialTheme() {
  const fromQuery = valid(new URLSearchParams(window.location.search).get('theme'))
  if (fromQuery) return fromQuery
  try {
    const stored = valid(window.localStorage.getItem(STORAGE_KEY))
    if (stored) return stored
  } catch {
    // localStorage unavailable (private mode or disabled): fall through
  }
  return serverTheme()
}

export function applyTheme(theme) {
  document.documentElement.setAttribute('data-theme', theme)
}

export function persistTheme(theme) {
  try {
    window.localStorage.setItem(STORAGE_KEY, theme)
  } catch {
    // ignore: the toggle still works for this page load
  }
}
