// Theme resolution, in order of precedence:
//   1. ?theme=light|dark on the URL (wins for this page load, is not persisted)
//   2. the choice saved by the header toggle (localStorage key sysops.theme)
//   3. the deployment default served by the backend (/api/ui-config, from the Helm value ui.theme)
//   4. dark

const STORAGE_KEY = 'sysops.theme';

export function isTheme(value) {
  return value === 'light' || value === 'dark';
}

export function queryTheme() {
  const param = new URLSearchParams(window.location.search).get('theme');
  return isTheme(param) ? param : null;
}

export function storedTheme() {
  try {
    const value = window.localStorage.getItem(STORAGE_KEY);
    return isTheme(value) ? value : null;
  } catch {
    return null;
  }
}

export function saveTheme(theme) {
  try {
    window.localStorage.setItem(STORAGE_KEY, theme);
  } catch {
    // storage unavailable (private mode, etc.): the toggle still works for this load
  }
}

export function applyTheme(theme) {
  document.documentElement.setAttribute('data-theme', theme);
}

export async function serverTheme() {
  try {
    const response = await fetch('/api/ui-config');
    if (!response.ok) return null;
    const config = await response.json();
    return isTheme(config.theme) ? config.theme : null;
  } catch {
    return null;
  }
}

/** The theme to show right now, before the server default is known. */
export function initialTheme() {
  return queryTheme() || storedTheme() || 'dark';
}
