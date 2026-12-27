/** Admin panel: login, layout, menu and page switching. */
import { Component, useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { request, mediaUrl, siteUrl } from '../lib/api';
import { useLocation, navigate, setBlocker } from '../lib/router';
import { AdminCtx, AdminLink, useAdmin as useAdminSafe, Modal, Field, Btn, Loading, Empty, useDebounced, isPdf } from './ui';
import { Ic } from './icons';
import Dashboard from './pages/Dashboard';
import Enquiries from './pages/Enquiries';
import { Buyers, Quotations, Orders } from './pages/Sales';
import Products from './pages/Products';
import Filters from './pages/Filters';
import Designs from './pages/Designs';
import Texts from './pages/Texts';
import Sections from './pages/Sections';
import Media from './pages/Media';
import Blog from './pages/Blog';
import { Users, Activity, Account, Backup } from './pages/System';

const LOGO = (import.meta.env.BASE_URL || '/') + 'img/logo.png'; 

const TOKEN_KEY = 'rsv_admin_token';
const getToken = () => { try { return localStorage.getItem(TOKEN_KEY); } catch { return null; } };
const setToken = v => { try { v ? localStorage.setItem(TOKEN_KEY, v) : localStorage.removeItem(TOKEN_KEY); } catch { /* private mode */ } };

const NAV = [
  ['Overview'],
  ['dashboard', 'Dashboard', 'dash', Dashboard],
  ['enquiries', 'Enquiries', 'inbox', Enquiries, 'enq'],
  ['Sales'],
  ['buyers', 'Buyers', 'users', Buyers, 'buy'],
  ['quotations', 'Quotations', 'quote', Quotations],
  ['orders', 'Orders', 'box', Orders, 'ord'],
  ['Catalogue'],
  ['products', 'Products', 'sock', Products],
  ['filters', 'Product filters', 'filter', Filters],
  ['designs', 'Design catalogue', 'grid', Designs],
  ['Website'],
  ['texts', 'Website texts', 'text', Texts],
  ['content', 'Page sections', 'blocks', Sections],
  ['media', 'Image library', 'image', Media],
  ['blog', 'News & articles', 'news', Blog],
  ['Admin'],
  ['users', 'Admin users', 'shield', Users, null, true],
  ['backup', 'Backup & restore', 'db', Backup],
  ['activity', 'Activity log', 'clock', Activity],
  ['account', 'My account', 'user', Account]
];
const PAGES = NAV.filter(n => n.length > 1);


export default function AdminApp() {
  const [token, setTok] = useState(getToken);
  const [me, setMe] = useState(null);
  const [fatal, setFatal] = useState(null);
  const [toasts, setToasts] = useState([]);
  const [confirmState, setConfirmState] = useState(null);
  const [picker, setPicker] = useState(null);
  const [counts, setCounts] = useState({});
  const tokenRef = useRef(token);
  tokenRef.current = token;

  const toast = useCallback((msg, type = 'ok') => {
    const id = Math.random();
    setToasts(t => [...t, { id, msg, type }]);
    setTimeout(() => setToasts(t => t.filter(x => x.id !== id)), type === 'err' ? 6000 : 3200);
  }, []);
  const fail = useCallback(e => { if (e && e.status !== 401) toast(e.message || 'Something went wrong', 'err'); }, [toast]);

  const logout = useCallback(() => {
    setToken(null);
    setTok(null);
    setMe(null);
  }, []);

  /** API call with the admin token; an expired login sends the admin back to the login page. */
  const api = useCallback(
    async (method, path, body, opts = {}) => {
      try {
        return await request(method, path, { body, token: tokenRef.current, ...opts });
      } catch (e) {
        if (e.status === 401 && !path.startsWith('/api/auth/login')) {
          if (tokenRef.current) toast('Session expired. Please log in again.', 'err');
          logout();
        }
        throw e;
      }
    },
    [logout, toast]
  );

  const confirm = useCallback(
    (message, opts = {}) => new Promise(resolve => setConfirmState({ message, ...opts, resolve })),
    []
  );
  const pickMedia = useCallback((opts = {}) => new Promise(resolve => setPicker({ ...opts, resolve })), []);

  const refreshCounts = useCallback(async () => {
    try {
      const d = await api('GET', '/api/admin/dashboard');
      setCounts({ enq: d.enquiriesByStatus.NEW || 0, buy: d.buyersPending || 0, ord: d.ordersActive || 0 });
      return d;
    } catch {
      return null;
    }
  }, [api]);

  useEffect(() => {
    if (!token) return;
    setFatal(null);
    api('GET', '/api/auth/me').then(setMe, e => e.status !== 401 && setFatal(e));
  }, [token]); // eslint-disable-line react-hooks/exhaustive-deps
  useEffect(() => { if (me) refreshCounts(); }, [me?.id]); // eslint-disable-line react-hooks/exhaustive-deps

  const onLogin = r => {
    setToken(r.token);
    setTok(r.token);
    setMe(r.admin);
    navigate('/admin/dashboard', { replace: true });
  };

  /** After a password change the server gives a fresh login token. */
  const updateToken = useCallback(t => { setToken(t); tokenRef.current = t; setTok(t); }, []);

  const ctx = useMemo(
    () => ({ me, setMe, api, toast, fail, confirm, pickMedia, counts, refreshCounts, logout, updateToken }),
    [me, api, toast, fail, confirm, pickMedia, counts, refreshCounts, logout, updateToken]
  );

  let body;
  if (!token) body = <Login api={api} onLogin={onLogin} />;
  else if (fatal) body = (
    <div className="login"><div className="form"><div className="box">
      <h2>Server not reachable</h2><p className="muted">{fatal.message}</p>
      <button className="btn pri" onClick={() => window.location.reload()}>Try again</button>
    </div></div></div>
  );
  else if (!me) body = <Loading />;
  else body = <Shell />;

  return (
    <AdminCtx.Provider value={ctx}>
      <div id="app" aria-live="polite">{body}</div>
      <div id="toasts" role="status" aria-live="polite">
        {toasts.map(t => (
          <div key={t.id} className={'toast ' + t.type}><Ic name={t.type === 'err' ? 'x' : 'check'} /><span>{t.msg}</span></div>
        ))}
      </div>
      {confirmState && (
        <ConfirmBox state={confirmState} done={ok => { confirmState.resolve(ok); setConfirmState(null); }} />
      )}
      {picker && <MediaPicker opts={picker} done={v => { picker.resolve(v); setPicker(null); }} />}
    </AdminCtx.Provider>
  );
}

// ---------------------------------------------------------------- layout
function Shell() {
  const { me, counts, confirm, logout } = useAdminSafe();
  const { path, query } = useLocation();
  const [menuOpen, setMenuOpen] = useState(false);
  const key = path.replace(/^\/admin\/?/, '').split('/')[0] || 'dashboard';
  let page = PAGES.find(n => n[0] === key) || PAGES[0];
  if (page[5] && me.role !== 'SUPER_ADMIN') page = PAGES[0];
  const Page = page[3];

  useEffect(() => {
    if (!/^\/admin\/[\w-]+/.test(path)) navigate('/admin/dashboard', { replace: true });
  }, [path]);
  useEffect(() => {
    document.title = page[1] + ' · RS Vediq Admin';
    setMenuOpen(false);
    window.scrollTo(0, 0);
    return () => setBlocker(null);
  }, [page[0]]); // eslint-disable-line react-hooks/exhaustive-deps

  const initials = (me.name || me.email).split(/\s+/).map(x => x[0]).join('').slice(0, 2).toUpperCase();
  return (
    <div className="shell">
      <aside className={'side' + (menuOpen ? ' open' : '')} id="side">
        <AdminLink className="brand" to="dashboard"><img src={LOGO} alt="" /><span><b>RS Vediq</b><small>Admin panel</small></span></AdminLink>
        <nav className="nav" aria-label="Admin">
          {NAV.map(n =>
            n.length === 1 ? <div className="grp" key={n[0]}>{n[0]}</div> : n[5] && me.role !== 'SUPER_ADMIN' ? null : (
              <AdminLink key={n[0]} to={n[0]} className={n[0] === page[0] ? 'on' : undefined} onClick={() => setMenuOpen(false)}>
                <Ic name={n[2]} /><span>{n[1]}</span>
                {n[4] && counts[n[4]] > 0 && <span className="count">{counts[n[4]]}</span>}
              </AdminLink>
            )
          )}
        </nav>
        <div className="foot"><a href={siteUrl('/')} target="_blank" rel="noopener">View website ↗</a></div>
      </aside>
      {menuOpen && <div className="scrim" style={{ zIndex: 50 }} onClick={() => setMenuOpen(false)} />}
      <div className="main">
        <header className="topbar">
          <button className="btn icon ghost menu-btn" aria-label="Menu" onClick={() => setMenuOpen(true)}><Ic name="menu" /></button>
          <span className="crumb">{page[1]}</span>
          <span className="sp" />
          <a className="btn sm ghost" href={siteUrl('/')} target="_blank" rel="noopener"><Ic name="ext" /><span>Website</span></a>
          <div className="who">
            <div className="avatar" title={me.email}>{initials}</div>
            <button className="btn sm ghost" title="Log out" onClick={async () => { if (await confirm('Log out of the admin panel?', { ok: 'Log out' })) logout(); }}>
              <Ic name="logout" /><span>Log out</span>
            </button>
          </div>
        </header>
        <main className="page" id="page">
          <PageBoundary key={page[0]}>
            <Page query={query} />
          </PageBoundary>
        </main>
      </div>
    </div>
  );
}
/** If a page crashes, show the error instead of a blank screen. */
class PageBoundary extends Component {
  constructor(p) { super(p); this.state = { error: null }; }
  static getDerivedStateFromError(error) { return { error }; }
  render() {
    if (this.state.error) return <div className="card"><Empty>{String(this.state.error.message || this.state.error)}</Empty></div>;
    return this.props.children;
  }
}

// ---------------------------------------------------------------- login
function Login({ api, onLogin }) {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [show, setShow] = useState(false);
  const [alert, setAlert] = useState('');
  const [challenge, setChallenge] = useState(null);
  const [code, setCode] = useState('');
  const codeForm = useRef(null);

  const submit = async e => {
    e?.preventDefault();
    setAlert('');
    if (!email.trim() || !password) return setAlert('Enter your email and password.');
    try {
      const r = await api('POST', '/api/auth/login', { email: email.trim(), password });
      if (r.twoFactorRequired) { setChallenge(r.challenge); setCode(''); return; }
      onLogin(r);
    } catch (err) { setAlert(err.message); }
  };
  const verify = async e => {
    e?.preventDefault();
    if (code.length !== 6) return setAlert('Enter the 6-digit code.');
    setAlert('');
    try {
      onLogin(await api('POST', '/api/auth/login/verify', { challenge, code }));
    } catch (err) {
      setAlert(err.message);
      setCode('');
      if (/expired|again/i.test(err.message)) setTimeout(() => setChallenge(null), 2500);
    }
  };
  useEffect(() => { if (challenge && code.length === 6) verify(); }, [code]); // eslint-disable-line react-hooks/exhaustive-deps

  return (
    <div className="login">
      <div className="art">
        <div>
          {/* <img src={LOGO} alt="" /> */}
          <img className="logo" src={LOGO} alt="" />
          <h1>RS Vediq International</h1>
          <p>Manage the website, product range, design catalogue and buyer enquiries from one place.</p>
          <ul><li>Every text and photo on the website is editable</li><li>Enquiries arrive here instantly</li><li>Changes go live as soon as you save</li></ul>
        </div>
        <p className="small" style={{ opacity: 0.75 }}>Socks · Domestic wholesale · Export · OEM</p>
      </div>
      <div className="form">
        {!challenge ? (
          <form className="box" noValidate onSubmit={submit}>
            <h2>Admin login</h2>
            <p className="muted" style={{ margin: '0 0 22px' }}>Sign in to manage your website.</p>
            {alert && <div className="alert err">{alert}</div>}
            <Field label="Email"><input className="input" type="email" autoComplete="username" required autoFocus value={email} onChange={e => setEmail(e.target.value)} name="email" /></Field>
            <Field label="Password">
              <div style={{ position: 'relative' }}>
                <input className="input" type={show ? 'text' : 'password'} autoComplete="current-password" required style={{ paddingRight: 44 }} value={password} onChange={e => setPassword(e.target.value)} name="password" />
                <button type="button" className="btn icon ghost" aria-label="Show password" style={{ position: 'absolute', right: 3, top: 3 }} onClick={() => setShow(!show)}><Ic name="eye" /></button>
              </div>
            </Field>
            <Btn type="submit" className="pri" style={{ width: '100%', minHeight: 44, marginTop: 6 }} onClick={submit}>Log in</Btn>
            <p className="small faint" style={{ marginTop: 18 }}>Forgot your password? Ask the main admin to set a new one in Admin users.</p>
          </form>
        ) : (
          <form className="box" noValidate onSubmit={verify} ref={codeForm}>
            <h2><Ic name="shield" /> 2-step check</h2>
            <p className="muted" style={{ margin: '0 0 22px' }}>Open your authenticator app (Google Authenticator, Microsoft Authenticator…) and enter the 6-digit code for <b>RS Vediq Admin</b>.</p>
            {alert && <div className="alert err">{alert}</div>}
            <Field label="6-digit code">
              <input className="input" name="code" inputMode="numeric" autoComplete="one-time-code" maxLength={6} autoFocus value={code}
                onChange={e => setCode(e.target.value.replace(/\D/g, '').slice(0, 6))} style={{ fontSize: 22, letterSpacing: '.4em', textAlign: 'center' }} />
            </Field>
            <Btn type="submit" className="pri" style={{ width: '100%', minHeight: 44 }} onClick={verify}>Verify &amp; log in</Btn>
            <p className="small" style={{ marginTop: 18 }}><a href="/admin" onClick={e => { e.preventDefault(); setChallenge(null); setAlert(''); }}>← Back to login</a></p>
            <p className="small faint">Lost your phone? Ask the main admin to set a new password for you — that also switches off 2-step login.</p>
          </form>
        )}
      </div>
    </div>
  );
}

// ---------------------------------------------------------------- confirm & image picker
function ConfirmBox({ state, done }) {
  const { message, title = 'Please confirm', ok = 'Yes, continue', danger = false } = state;
  const yes = useRef(null);
  useEffect(() => { setTimeout(() => yes.current?.focus(), 40); }, []);
  return (
    <Modal title={title} size="narrow" onClose={() => done(false)} autoFocus={false}
      footer={<><button className="btn" onClick={() => done(false)}>Cancel</button><button ref={yes} className={'btn ' + (danger ? 'solid-danger' : 'pri')} onClick={() => done(true)}>{ok}</button></>}>
      <p style={{ margin: 0 }}>{message}</p>
    </Modal>
  );
}

function MediaPicker({ opts, done }) {
  const { api, toast, fail } = useAdminSafe();
  const { multiple = false, title, files = false } = opts;
  const [items, setItems] = useState(null);
  const [picked, setPicked] = useState([]);
  const [q, setQ] = useState('');
  const dq = useDebounced(q);
  const load = useCallback(async () => {
    try {
      const r = await api('GET', '/api/admin/media?size=200&q=' + encodeURIComponent(dq));
      setItems(r.page.content.filter(x => files || x.contentType !== 'application/pdf'));
    } catch (e) { fail(e); }
  }, [api, dq, files, fail]);
  useEffect(() => { load(); }, [load]);
  const toggle = u => setPicked(p => (multiple ? (p.includes(u) ? p.filter(x => x !== u) : [...p, u]) : [u]));
  const upload = async e => {
    const list = [...e.target.files];
    e.target.value = '';
    if (!list.length) return;
    const fd = new FormData();
    list.forEach(f => fd.append('files', f));
    try {
      const up = await api('POST', '/api/admin/media', fd);
      toast(up.length + ' image(s) uploaded');
      setPicked(p => (multiple ? [...p, ...up.map(x => x.url)] : [up[0].url]));
      load();
    } catch (err) { fail(err); }
  };
  const finish = () => done(multiple ? picked : picked[0]);
  return (
    <Modal title={title || (multiple ? 'Choose images' : 'Choose an image')} size="wide" onClose={() => done(null)}
      footer={<>
        <span className="muted small" style={{ marginRight: 'auto' }}>{picked.length ? picked.length + ' selected' : ''}</span>
        <button className="btn" onClick={() => done(null)}>Cancel</button>
        <button className="btn pri" disabled={!picked.length} onClick={finish}>Use {multiple ? 'selected' : 'image'}</button>
      </>}>
      <div className="toolbar">
        <div className="search"><Ic name="search" /><input className="input" placeholder="Search by file name" value={q} onChange={e => setQ(e.target.value)} /></div>
        <span style={{ flex: 1 }} />
        <label className="btn"><Ic name="upload" /> Upload new<input type="file" accept={'image/jpeg,image/png,image/webp,image/gif' + (files ? ',application/pdf' : '')} multiple hidden onChange={upload} /></label>
      </div>
      <div className="mgrid">
        {!items ? <div className="loading" style={{ gridColumn: '1/-1' }}><div className="spin" /></div>
          : items.length ? items.map(x => (
            <button type="button" key={x.id} className={'mitem' + (picked.includes(x.url) ? ' sel' : '')} title={x.fileName}
              onClick={() => toggle(x.url)} onDoubleClick={() => { if (!multiple) done(x.url); }}>
              {x.contentType === 'application/pdf' || isPdf(x.url) ? <div className="pdf-tile">PDF</div> : <img src={mediaUrl(x.url)} alt="" loading="lazy" />}
              <div className="meta">{x.fileName}</div>
            </button>
          )) : <div style={{ gridColumn: '1/-1' }}><Empty icon="image">No images yet. Upload one.</Empty></div>}
      </div>
    </Modal>
  );
}
