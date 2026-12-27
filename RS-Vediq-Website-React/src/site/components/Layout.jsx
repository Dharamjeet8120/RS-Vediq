/** Header, footer and the always-visible pieces of the website. */
import { useEffect, useState } from 'react';
import { useSite } from '../SiteContext';
import { Link, useLocation } from '../../lib/router';
import { safeLink, isExternal } from '../../lib/util';
import { SOCIAL_NAMES, SocialIcon, WhatsAppIcon, UserIcon, ListIcon } from '../icons';

const tel = p => '+' + String(p).replace(/\D/g, '').replace(/^0+/, '');

export function Announcement() {
  const { s } = useSite();
  if (s('announcement.enabled') !== 'true' || !s('announcement.text')) return null;
  const href = safeLink(s('announcement.link'));
  return (
    <div className="announce">
      {href ? isExternal(href) ? <a href={href} target="_blank" rel="noopener">{s('announcement.text')} →</a> : <Link to={href}>{s('announcement.text')} →</Link> : s('announcement.text')}
    </div>
  );
}

export function Topbar() {
  const { s, phones, email, hindiOn, isHi, setLang, buyer, t } = useSite();
  return (
    <div className="topbar">
      <div className="tb">
        <span>{s('topbar.text') || 'Domestic wholesale · Export · OEM'}</span>
        <span>
          {[...phones.map(p => <a key={p} href={'tel:' + tel(p)}>{p}</a>), email && <a key="m" href={'mailto:' + email}>{email}</a>]
            .filter(Boolean)
            .flatMap((el, i) => (i ? [' · ', el] : [el]))}
        </span>
        <span className="tbx">
          {hindiOn && (
            <button type="button" className="lang" lang={isHi ? 'en' : 'hi'} onClick={() => setLang(isHi ? 'en' : 'hi')}>
              {isHi ? 'English' : 'हिंदी'}
            </button>
          )}
          <Link to="/account">
            <UserIcon />
            <span>{buyer ? (buyer.buyer?.name || '').split(' ')[0] + ' · ' + t('My account') : t('Buyer login')}</span>
          </Link>
        </span>
      </div>
    </div>
  );
}

const NAV = [
  ['/', 'Home'],
  ['/products', 'Products'],
  ['/wholesale', 'Wholesale India'],
  ['/export', 'Export'],
  ['/oem', 'OEM & Private Label'],
  ['/about', 'About'],
  ['/blog', 'News']
];

export function Header() {
  const { s, t, media, posts } = useSite();
  const { path } = useLocation();
  const section = '/' + (path.split('/')[1] || '');
  return (
    <header>
      <div className="hd">
        <Link className="logo" to="/" aria-label={(s('company.name') || 'RS Vediq International') + ' home'}>
          <img src={media(s('company.logo')) || '/img/logo.png'} alt="" width="54" height="54" className="hlogo" />
          <span>
            <span>{s('company.name') || 'RS Vediq International'}</span>
            {s('company.tagline') && <small>{s('company.tagline')}</small>}
          </span>
        </Link>
        <nav id="nav" aria-label="Main">
          {NAV.filter(([to]) => to !== '/blog' || posts.length).map(([to, label]) => (
            <Link key={to} to={to} className={section === to ? 'on' : undefined}>
              {t(label)}
            </Link>
          ))}
          <Link to="/contact" className={'cta' + (section === '/contact' ? ' on' : '')}>
            {t('Get a Quote')}
          </Link>
        </nav>
      </div>
    </header>
  );
}

export function CtaBand() {
  const { s, t, whatsapp } = useSite();
  return (
    <div className="cta-band">
      <div className="wrap">
        <div>
          <h2>{s('cta.title')}</h2>
          <p>{s('cta.body')}</p>
        </div>
        <div className="row">
          <Link className="btn white" to="/contact">{t('Request a quote')}</Link>
          <a className="btn ghost" href={'https://wa.me/' + whatsapp} target="_blank" rel="noopener">{t('WhatsApp us')}</a>
        </div>
      </div>
    </div>
  );
}

export function Footer() {
  const { s, media, email, phones, posts, t } = useSite();
  const social = SOCIAL_NAMES.map(k => [k, safeLink(s('social.' + k))]).filter(([, u]) => isExternal(u));
  const name = s('company.name') || 'RS Vediq International';
  return (
    <footer className="band">
      <div className="wrap">
        <div className="g3">
          <div>
            <div className="flogo">
              <img src={media(s('company.logo')) || '/img/logo.png'} alt="" width="56" height="56" style={{ background: '#fff', borderRadius: 10, padding: 4 }} />
              <h3>{name}</h3>
            </div>
            <p>{s('footer.about')}</p>
            {social.length > 0 && (
              <div className="social">
                {social.map(([k, u]) => (
                  <a key={k} href={u} target="_blank" rel="noopener" aria-label={k}>
                    <SocialIcon name={k} />
                  </a>
                ))}
              </div>
            )}
          </div>
          <div>
            <h3>Pages</h3>
            <p>
              <Link to="/products">{t('Products')}</Link> · <Link to="/wholesale">{t('Wholesale India')}</Link> · <Link to="/export">{t('Export')}</Link> ·{' '}
              <Link to="/oem">OEM</Link> · <Link to="/about">{t('About')}</Link>
              {posts.length > 0 && (
                <>
                  {' · '}
                  <Link to="/blog">{t('News')}</Link>
                </>
              )}{' '}
              · <Link to="/account">{t('Buyer login')}</Link>
            </p>
          </div>
          <div>
            <h3>Contact</h3>
            <p style={{ whiteSpace: 'pre-line' }}>{[email, ...phones, s('contact.address')].filter(Boolean).join('\n')}</p>
          </div>
        </div>
        <div className="ft">
          <span>
            © {new Date().getFullYear()} {name}. All rights reserved.
          </span>
          <span>{s('footer.registrations')}</span>
        </div>
      </div>
    </footer>
  );
}

/** WhatsApp button, enquiry-list button and the message strip. */
export function Floating() {
  const { whatsapp, cart, setCartOpen, t, bump, toastMsg } = useSite();
  const [anim, setAnim] = useState(false);
  useEffect(() => {
    if (!bump) return;
    setAnim(false);
    const id = requestAnimationFrame(() => setAnim(true));
    return () => cancelAnimationFrame(id);
  }, [bump]);
  return (
    <>
      <a className="wa" href={'https://wa.me/' + whatsapp} target="_blank" rel="noopener" aria-label="Chat on WhatsApp">
        <WhatsAppIcon />
      </a>
      {cart.length > 0 && (
        <button className={'cartfab' + (anim ? ' bump' : '')} type="button" onClick={() => setCartOpen(true)} aria-label="Enquiry list">
          <ListIcon />
          <span>{t('Enquiry list')}</span>
          <b>{cart.length}</b>
        </button>
      )}
      <div className={'toast' + (toastMsg ? ' on' : '')} role="status" aria-live="polite">
        {toastMsg}
      </div>
    </>
  );
}
