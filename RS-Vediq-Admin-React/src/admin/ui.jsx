/** Building blocks of the admin panel: windows, form fields, buttons, image picker … */
import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { Ic } from './icons';
import { mediaUrl } from '../lib/api';
import { Link, navigate } from '../lib/router';

/** Links inside the admin: <AdminLink to="enquiries?open=3"> → /admin/enquiries?open=3 */
export const adminPath = p => '/admin/' + String(p).replace(/^\/+/, '');
export const go = (p, opts) => navigate(adminPath(p), opts);
export function AdminLink({ to, ...rest }) {
  return <Link to={adminPath(to)} {...rest} />;
}

export const AdminCtx = createContext(null);
export const useAdmin = () => useContext(AdminCtx);

// ---------------------------------------------------------------- formatting
export const fmtDate = d => (d ? new Date(d).toLocaleString('en-IN', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' }) : '—');
export const fmtDay = d => (d ? new Date(d).toLocaleDateString('en-IN', { day: '2-digit', month: 'short' }) : '');
export const ago = d => {
  if (!d) return '';
  const s = (Date.now() - new Date(d).getTime()) / 1000;
  if (s < 60) return 'just now';
  if (s < 3600) return Math.floor(s / 60) + ' min ago';
  if (s < 86400) return Math.floor(s / 3600) + ' h ago';
  if (s < 86400 * 7) return Math.floor(s / 86400) + ' d ago';
  return fmtDay(d);
};
export const kb = b => (b > 1048576 ? (b / 1048576).toFixed(1) + ' MB' : Math.max(1, Math.round(b / 1024)) + ' KB');
export const isPdf = u => /\.pdf($|\?)/i.test(u || '');
export const todayIso = (plus = 0) => {
  const d = new Date();
  d.setDate(d.getDate() + plus);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
};
export const parseItems = j => {
  if (Array.isArray(j)) return j;
  try {
    return JSON.parse(j || '[]') || [];
  } catch {
    return [];
  }
};
export const STATUS = { NEW: 'New', CONTACTED: 'Contacted', QUOTED: 'Quoted', WON: 'Won', LOST: 'Lost', SPAM: 'Spam' };
export const Badge = ({ s }) => <span className={'badge b-' + s}>{STATUS[s] || s}</span>;

/** Download a file returned by the API (CSV, backup …). */
export async function downloadResponse(res, name) {
  const a = document.createElement('a');
  a.href = URL.createObjectURL(await res.blob());
  a.download = name;
  a.click();
  setTimeout(() => URL.revokeObjectURL(a.href), 3000);
}

export function useDebounced(value, ms = 300) {
  const [v, setV] = useState(value);
  useEffect(() => {
    const t = setTimeout(() => setV(value), ms);
    return () => clearTimeout(t);
  }, [value, ms]);
  return v;
}

// ---------------------------------------------------------------- layers (Escape closes the top one)
const layers = [];
document.addEventListener('keydown', e => {
  if (e.key === 'Escape' && layers.length) layers[layers.length - 1]();
});
function useLayer(onClose) {
  const ref = useRef(onClose);
  ref.current = onClose;
  useEffect(() => {
    const fn = () => ref.current && ref.current();
    layers.push(fn);
    const prev = document.activeElement;
    return () => {
      const i = layers.indexOf(fn);
      if (i >= 0) layers.splice(i, 1);
      if (prev && prev.focus && document.contains(prev)) prev.focus();
    };
  }, []);
}

export function Modal({ title, size = '', onClose, footer, children, autoFocus = true }) {
  useLayer(onClose);
  const box = useRef(null);
  useEffect(() => {
    if (!autoFocus) return;
    setTimeout(() => {
      const f = box.current?.querySelector('input:not([type=hidden]):not([type=checkbox]):not([readonly]),textarea,select');
      (f || box.current?.querySelector('[data-x]'))?.focus();
    }, 30);
  }, []); // eslint-disable-line react-hooks/exhaustive-deps
  return createPortal(
    <div className="overlay" onMouseDown={e => e.target === e.currentTarget && onClose()}>
      <div className={'modal ' + size} role="dialog" aria-modal="true" aria-label={title} ref={box}>
        <div className="mh">
          <h2>{title}</h2>
          <button type="button" className="btn icon ghost" data-x aria-label="Close" onClick={onClose}><Ic name="x" /></button>
        </div>
        <div className="mb">{children}</div>
        {footer && <div className="mf">{footer}</div>}
      </div>
    </div>,
    document.body
  );
}

export function Drawer({ title, onClose, footer, children }) {
  useLayer(onClose);
  return createPortal(
    <>
      <div className="scrim" onClick={onClose} />
      <aside className="drawer" role="dialog" aria-modal="true" aria-label={title}>
        <div className="mh">
          <h2>{title}</h2>
          <button type="button" className="btn icon ghost" aria-label="Close" onClick={onClose}><Ic name="x" /></button>
        </div>
        <div className="mb">{children}</div>
        {footer && <div className="mf">{footer}</div>}
      </aside>
    </>,
    document.body
  );
}

// ---------------------------------------------------------------- buttons & fields
/** Button that shows a spinner while its async onClick runs. */
export function Btn({ onClick, children, className = '', disabled, type = 'button', ...rest }) {
  const [busy, setBusy] = useState(false);
  const alive = useRef(true);
  useEffect(() => () => { alive.current = false; }, []);
  const click = async e => {
    if (!onClick) return;
    // A submit button runs onClick itself (also on Enter in a field) — no second run through the form's submit
    if (type === 'submit') e.preventDefault();
    const r = onClick(e);
    if (r && typeof r.then === 'function') {
      setBusy(true);
      try {
        await r;
      } finally {
        if (alive.current) setBusy(false);
      }
    }
  };
  return (
    <button type={type} className={'btn ' + className} disabled={disabled || busy} onClick={click} {...rest}>
      {busy && <span className="spin" />}
      {children}
    </button>
  );
}

export function Field({ label, help, error, children, style }) {
  return (
    <div className={'field' + (error ? ' invalid' : '')} style={style}>
      {label && <label>{label}</label>}
      {children}
      {help && <div className="help">{help}</div>}
      {error && <div className="err">{error}</div>}
    </div>
  );
}

/** Text input bound to form[name]. */
export function Input({ form, setForm, name, type = 'text', ...rest }) {
  return <input className="input" type={type} name={name} value={form[name] ?? ''} onChange={e => setForm(f => ({ ...f, [name]: e.target.value }))} {...rest} />;
}
export function Area({ form, setForm, name, ...rest }) {
  return <textarea className="input" name={name} value={form[name] ?? ''} onChange={e => setForm(f => ({ ...f, [name]: e.target.value }))} {...rest} />;
}
export function Select({ value, onChange, options, ...rest }) {
  return (
    <select className="input" value={value ?? ''} onChange={e => onChange(e.target.value)} {...rest}>
      {options.map(o => (Array.isArray(o) ? <option key={o[0]} value={o[0]}>{o[1]}</option> : <option key={o}>{o}</option>))}
    </select>
  );
}
export function Switch({ checked, onChange, label }) {
  return (
    <label className="switch">
      <input type="checkbox" checked={!!checked} onChange={e => onChange(e.target.checked)} />
      <span className="tr" />
      {label && <span>{label}</span>}
    </label>
  );
}

export function PageHeader({ title, sub, actions }) {
  return (
    <div className="ph">
      <div className="t">
        <h1>{title}</h1>
        {sub && <p>{sub}</p>}
      </div>
      <div className="acts">{actions}</div>
    </div>
  );
}

export function Empty({ icon = 'inbox', children }) {
  return (
    <div className="empty">
      <Ic name={icon} />
      <div>{children}</div>
    </div>
  );
}

export function Loading() {
  return (
    <div className="loading"><div className="spin" />Loading…</div>
  );
}

export function Pager({ data, onPage, showRange = false }) {
  if (!data || data.totalPages <= 1) {
    if (!showRange || !data || !data.content?.length) return null;
  }
  const from = data.page * data.size + 1, to = from + data.content.length - 1;
  return (
    <div className="pager">
      <span>{showRange ? `${from}–${to} of ${data.totalElements}` : `Page ${data.page + 1} of ${data.totalPages}`}</span>
      <button className="btn sm" disabled={data.page === 0} onClick={() => onPage(data.page - 1)}>Previous</button>
      <button className="btn sm" disabled={data.page >= data.totalPages - 1} onClick={() => onPage(data.page + 1)}>Next</button>
    </div>
  );
}

export function Tabs({ items, value, onChange }) {
  return (
    <div className="tabs">
      {items.map(([k, label, n]) => (
        <button key={k} className={k === value ? 'on' : ''} onClick={() => onChange(k)}>
          {label}
          {n != null && <span className="n">{n}</span>}
        </button>
      ))}
    </div>
  );
}

export function Search({ value, onChange, placeholder }) {
  return (
    <div className="search">
      <Ic name="search" />
      <input className="input" value={value} placeholder={placeholder} onChange={e => onChange(e.target.value)} />
    </div>
  );
}

/** Field errors from the server ({ fields: { name: 'message' } }) or a toast for other errors. */
export function useFormErrors() {
  const { fail } = useAdmin();
  const [errors, setErrors] = useState({});
  const show = useCallback(
    err => {
      const f = (err && err.fields) || {};
      setErrors(f);
      if (!Object.keys(f).length && err) fail(err);
    },
    [fail]
  );
  return [errors, show, setErrors];
}

// ---------------------------------------------------------------- image field
export function ImageField({ value, onChange, fit }) {
  const { pickMedia } = useAdmin();
  return (
    <div className="imgfield">
      <div className={'prev' + (fit ? ' fit' : '')} style={value ? { backgroundImage: `url('${mediaUrl(value).replace(/'/g, '%27')}')` } : undefined}>{value ? '' : 'No image'}</div>
      <div style={{ display: 'grid', gap: 6 }}>
        <button type="button" className="btn sm" onClick={async () => { const u = await pickMedia(); if (u) onChange(u); }}>
          <Ic name="image" /> Choose image
        </button>
        {value && <button type="button" className="btn sm ghost danger" onClick={() => onChange('')}>Remove</button>}
      </div>
    </div>
  );
}

// ---------------------------------------------------------------- drag to reorder
/**
 * Drag-and-drop ordering for rows or cards.
 * const { items, bind } = useSortable(list, ids => save(ids));  <tr {...bind(item, i)}>
 */
export function useSortable(list, onDone, { handle = true } = {}) {
  const [items, setItems] = useState(list);
  const drag = useRef(null);
  const moved = useRef(false);
  const armed = useRef(false);
  const itemsRef = useRef(items);
  itemsRef.current = items;
  // follow the list from the page, but ignore a new array that holds the very same items
  useEffect(() => {
    setItems(cur => (cur.length === list.length && cur.every((x, i) => x === list[i]) ? cur : list));
  }, [list]);
  const bind = (item, index) => ({
    draggable: handle ? undefined : true,
    'data-id': item.id,
    onMouseDown: e => {
      armed.current = !handle || !!e.target.closest('.drag');
      if (handle) e.currentTarget.draggable = armed.current;
    },
    onDragStart: e => {
      if (!armed.current) return e.preventDefault();
      drag.current = index;
      moved.current = false;
      e.currentTarget.classList.add('dragging');
      e.dataTransfer.effectAllowed = 'move';
      try { e.dataTransfer.setData('text/plain', String(item.id)); } catch { /* old browsers */ }
    },
    onDragOver: e => {
      const from = drag.current;
      if (from == null || from === index) return;
      e.preventDefault();
      setItems(cur => {
        const next = [...cur];
        const [x] = next.splice(from, 1);
        next.splice(index, 0, x);
        return next;
      });
      drag.current = index;
      moved.current = true;
    },
    onDragEnd: e => {
      e.currentTarget.classList.remove('dragging');
      if (handle) e.currentTarget.draggable = false;
      drag.current = null;
      if (moved.current) onDone(itemsRef.current.map(x => x.id));
    }
  });
  return { items, bind };
}
