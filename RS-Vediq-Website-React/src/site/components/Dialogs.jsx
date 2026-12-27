/** Enquiry-list drawer, buyer login window and the product window. */
import { useEffect, useState } from 'react';
import { useSite } from '../SiteContext';
import { navigate, Link } from '../../lib/router';
import { useDialog, Price, Specs } from './Common';

// ---------------------------------------------------------------- enquiry list
export function CartDrawer() {
  const { cart, cartOpen, setCartOpen, removeFromCart, setQty, setKind, t, media } = useSite();
  const close = () => setCartOpen(false);
  const ref = useDialog(cartOpen, close);
  const go = k => {
    setKind(k);
    close();
    navigate('/contact' + (k === 'SAMPLE' ? '?samples=1' : ''));
  };
  return (
    <div className={'sheet' + (cartOpen ? ' on' : '')} role="dialog" aria-modal="true" aria-labelledby="cart-t" onClick={e => e.target === e.currentTarget && close()}>
      <div className="panel" ref={ref}>
        <div className="sh">
          <h2 id="cart-t">{t('Your enquiry list')}</h2>
          <button className="x" type="button" aria-label="Close" onClick={close}>×</button>
        </div>
        <div className="sb">
          {cart.length ? (
            cart.map(x => {
              const product = x.code.startsWith('P:');
              return (
                <div className="ci" key={x.code}>
                  {x.img ? <img src={media(x.img)} alt="" /> : <span />}
                  <div>
                    <b>{product ? x.name : x.code}</b>
                    <small>{product ? t('Products') : x.name}</small>
                  </div>
                  <div className="q">
                    <input type="number" min="0" step="100" inputMode="numeric" placeholder={t('Pairs')} aria-label={t('Qty (pairs)')} value={x.qty} onChange={e => setQty(x.code, e.target.value)} />
                    <button type="button" className="rm" aria-label={t('Remove')} onClick={() => { removeFromCart(x.code); if (cart.length === 1) close(); }}>✕</button>
                  </div>
                </div>
              );
            })
          ) : (
            <>
              <p style={{ marginTop: 14 }}><b>{t('Your list is empty.')}</b></p>
              <p className="note">{t('Add designs from the design catalogue with +, or products with “Add to enquiry list”.')}</p>
            </>
          )}
        </div>
        {cart.length > 0 && (
          <div className="sf">
            <button className="btn" type="button" onClick={() => go('QUOTE')}>{t('Request quotation')}</button>
            <button className="btn ghost" type="button" onClick={() => go('SAMPLE')}>{t('Request samples')}</button>
          </div>
        )}
      </div>
    </div>
  );
}

// ---------------------------------------------------------------- buyer login / register
export function AuthForm({ inPage = false, onDone }) {
  const { t, buyerApi, saveBuyer, toast } = useSite();
  const [tab, setTab] = useState('login');
  const [f, setF] = useState({ name: '', company: '', email: '', phone: '', location: '', password: '', website: '' });
  const [err, setErr] = useState('');
  const [busy, setBusy] = useState(false);
  const login = tab === 'login';
  const set = k => e => setF({ ...f, [k]: e.target.value });

  const submit = async e => {
    e.preventDefault();
    setErr('');
    if (!f.email || !f.password || (!login && (!f.name || !f.phone))) return setErr('Please fill in all fields marked *.');
    setBusy(true);
    try {
      if (!login) {
        await buyerApi('POST', '/api/buyer/register', f);
        if (f.website) return; // spam trap
      }
      const r = await buyerApi('POST', '/api/buyer/login', { email: f.email, password: f.password });
      saveBuyer({ token: r.token, buyer: r.buyer });
      toast(login ? 'Welcome, ' + (r.buyer.name || '').split(' ')[0] : 'Account created — we will approve it soon');
      if (onDone) onDone();
    } catch (x) {
      setErr((x.fields && Object.values(x.fields)[0]) || x.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <>
      <h2 id="auth-t" style={{ marginRight: 40 }}>{t(login ? 'Buyer login' : 'Create account')}</h2>
      <p className="note" style={{ fontSize: 15 }}>
        {login ? 'Registered buyers see wholesale prices, their quotations and order status.' : 'Register once — after we approve your account you can see our wholesale price list.'}
      </p>
      <div className="tabs2" role="tablist">
        <button type="button" role="tab" aria-selected={login} onClick={() => setTab('login')}>{t('Log in')}</button>
        <button type="button" role="tab" aria-selected={!login} onClick={() => setTab('register')}>{t('Register')}</button>
      </div>
      <form className="one" noValidate onSubmit={submit}>
        {!login && (
          <>
            <label>{t('Your name *')}<input value={f.name} onChange={set('name')} required autoComplete="name" maxLength={120} /></label>
            <label>{t('Company')}<input value={f.company} onChange={set('company')} autoComplete="organization" maxLength={150} /></label>
          </>
        )}
        <label>{t('Email')} *<input type="email" value={f.email} onChange={set('email')} required autoComplete={login ? 'username' : 'email'} maxLength={150} autoFocus={!inPage} /></label>
        {!login && (
          <>
            <label>{t('Phone / WhatsApp')} *<input type="tel" value={f.phone} onChange={set('phone')} required autoComplete="tel" maxLength={30} /></label>
            <label>{t('Country / City')}<input value={f.location} onChange={set('location')} maxLength={150} /></label>
          </>
        )}
        <label>{t('Password')} *<input type="password" value={f.password} onChange={set('password')} required autoComplete={login ? 'current-password' : 'new-password'} maxLength={72} minLength={login ? undefined : 8} /></label>
        {!login && (
          <>
            <p className="note" style={{ margin: '-6px 0 0' }}>At least 8 characters with letters and numbers.</p>
            <label className="hp" aria-hidden="true">Website<input tabIndex={-1} autoComplete="off" value={f.website} onChange={set('website')} /></label>
          </>
        )}
        <p className="form-err" role="alert">{err}</p>
        <button className="btn" type="submit" disabled={busy}>{busy ? '…' : t(login ? 'Log in' : 'Create account')}</button>
        {login && <p className="note" style={{ margin: 0 }}>Forgot your password? Message us on WhatsApp and we will set a new one.</p>}
      </form>
    </>
  );
}

export function AuthModal() {
  const { authOpen, setAuthOpen } = useSite();
  const close = () => setAuthOpen(false);
  const ref = useDialog(authOpen, close);
  if (!authOpen) return null;
  return (
    <div className="sheet center on" role="dialog" aria-modal="true" aria-labelledby="auth-t" onClick={e => e.target === e.currentTarget && close()}>
      <div className="panel" ref={ref}>
        <button className="x" type="button" aria-label="Close" onClick={close}>×</button>
        <AuthForm onDone={close} />
      </div>
    </div>
  );
}

// ---------------------------------------------------------------- product window
export function ProductModal({ product, onClose }) {
  const { t, media, whatsapp, inCart, addToCart, toast } = useSite();
  const open = !!product;
  const ref = useDialog(open, onClose);
  const [k, setK] = useState(0);
  useEffect(() => setK(0), [product?.slug]);
  if (!product) return null;
  const p = product;
  const imgs = [p.img, ...(p.gallery || [])].filter(Boolean);
  const code = 'P:' + p.slug;
  const copyLink = async () => {
    const u = window.location.origin + '/products/' + p.slug;
    try {
      await navigator.clipboard.writeText(u);
      toast(t('Link copied'));
    } catch {
      window.prompt('Copy this link:', u);
    }
  };
  return (
    <div id="pm" className="on" role="dialog" aria-modal="true" aria-labelledby="pm-title" onClick={e => e.target === e.currentTarget && onClose()}>
      <div className="box" ref={ref}>
        <button className="x" type="button" aria-label="Close" onClick={onClose}>×</button>
        <div>
          <img className={'main' + (p.wide && k === 0 ? ' fit' : '')} src={media(imgs[k] || '')} alt={p.name} />
          {imgs.length > 1 && (
            <div className="thumbs">
              {imgs.map((u, i) => (
                <button type="button" key={u + i} aria-label={'Photo ' + (i + 1)} aria-pressed={i === k} onClick={() => setK(i)}>
                  <img src={media(u)} alt="" loading="lazy" />
                </button>
              ))}
            </div>
          )}
        </div>
        <div>
          <h2 id="pm-title">{p.name}</h2>
          <Price product={p} big />
          {p.desc && <p>{p.desc}</p>}
          <div>{p.filters.map(x => <span className="tag" key={x}>{x}</span>)}</div>
          <Specs p={p} />
          <div className="row" style={{ marginTop: 22 }}>
            <button className="btn" type="button" disabled={inCart(code)} onClick={() => addToCart({ code, name: p.name, img: p.img })}>
              {inCart(code) ? t('Added to list ✓') : t('Add to enquiry list')}
            </button>
            <Link className="btn ghost" to={'/contact?product=' + encodeURIComponent(p.en)}>{t('Enquire now')}</Link>
            <a className="btn ghost" target="_blank" rel="noopener" href={'https://wa.me/' + whatsapp + '?text=' + encodeURIComponent('Hello, I am interested in ' + p.en + '. Please share price and minimum order.')}>WhatsApp</a>
          </div>
          <p style={{ marginTop: 14 }}>
            <button type="button" className="linkbtn" onClick={copyLink}>🔗 {t('Copy link to this product')}</button>
          </p>
        </div>
      </div>
    </div>
  );
}
