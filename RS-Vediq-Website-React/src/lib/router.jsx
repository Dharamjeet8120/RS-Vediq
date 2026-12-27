/**
 * Small router on top of the browser History API (no extra library).
 * Real addresses like /products/bamboo-socks or /admin/enquiries?open=3.
 */
import { useSyncExternalStore } from 'react';

const listeners = new Set();
let blocker = null; // () => true when the page has unsaved changes

const notify = () => listeners.forEach(fn => fn());
window.addEventListener('popstate', notify);

const subscribe = fn => {
  listeners.add(fn);
  return () => listeners.delete(fn);
};
const snapshot = () => window.location.pathname + window.location.search;

/** Current { path, query } — re-renders the component on every navigation. */
export function useLocation() {
  const full = useSyncExternalStore(subscribe, snapshot);
  const [path, search = ''] = full.split('?');
  return { path: path.replace(/\/+$/, '') || '/', query: new URLSearchParams(search), full };
}

/** Ask before leaving a page with unsaved changes. Pass null to clear. */
export function setBlocker(fn) {
  blocker = fn;
}

export function navigate(to, { replace = false } = {}) {
  if (to === snapshot()) return;
  if (blocker && blocker() && !window.confirm('You have unsaved changes on this page. Leave without saving?')) return;
  blocker = null;
  window.history[replace ? 'replaceState' : 'pushState'](null, '', to);
  notify();
}

/** <a> that changes page without reloading. */
export function Link({ to, onClick, children, ...rest }) {
  const handle = e => {
    if (onClick) onClick(e);
    if (e.defaultPrevented || e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey || rest.target) return;
    e.preventDefault();
    navigate(to);
  };
  return (
    <a href={to} onClick={handle} {...rest}>
      {children}
    </a>
  );
}

/** Match "/products/:slug" against a path → { slug } or null. */
export function match(pattern, path) {
  const p = pattern.split('/'), a = path.split('/');
  if (p.length !== a.length) return null;
  const out = {};
  for (let i = 0; i < p.length; i++) {
    if (p[i].startsWith(':')) out[p[i].slice(1)] = decodeURIComponent(a[i]);
    else if (p[i] !== a[i]) return null;
  }
  return out;
}
