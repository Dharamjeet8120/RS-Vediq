import { useEffect, useRef, useState } from 'react';
import { useSite } from '../SiteContext';
import { useLocation } from '../../lib/router';
import { request } from '../../lib/api';
import { lines } from '../../lib/util';

const tel = p => '+' + String(p).replace(/\D/g, '').replace(/^0+/, '');
const EMPTY = { name: '', company: '', email: '', phone: '', location: '', inquiryType: '', product: '', quantity: '', message: '', website: '' };

export default function Contact() {
  const site = useSite();
  const { s, settings, sec, products, t, phones, email, whatsapp, buyer, cart, kind, setKind, clearCart, setCartOpen, media } = site;
  const { query } = useLocation();
  const types = lines(settings['contact.form_types']);
  const typeList = types.length ? types : ['Domestic wholesale', 'Export order', 'OEM / private label'];
  const [f, setF] = useState(EMPTY);
  const [err, setErr] = useState('');
  const [state, setState] = useState('form'); // form | sent | offline
  const [sending, setSending] = useState(false);
  const [result, setResult] = useState({ ref: '', msg: '', text: '' });
  const nameRef = useRef(null);
  const set = k => e => setF({ ...f, [k]: e.target.value });

  // Fill in what we already know: buyer details, product / design / type from the link
  useEffect(() => {
    setF(prev => {
      const n = { ...prev };
      const b = buyer?.buyer;
      if (b) ['name', 'company', 'email', 'phone', 'location'].forEach(k => { if (!n[k] && b[k]) n[k] = b[k]; });
      const prod = query.get('product');
      if (prod) n.product = prod;
      const design = query.get('design');
      if (design && !n.message.includes(design)) n.message = (n.message ? n.message + '\n' : '') + 'Design ' + design + ': ';
      const type = query.get('type');
      if (type === 'export') n.inquiryType = typeList.find(x => /export/i.test(x)) || n.inquiryType;
      if (type === 'oem') n.inquiryType = typeList.find(x => /oem|private/i.test(x)) || n.inquiryType;
      if (query.get('samples') && !n.message) n.message = 'Please send samples of the designs in my list.';
      return n;
    });
    if (query.get('samples')) setKind('SAMPLE');
  }, [query.toString(), buyer?.token]); // eslint-disable-line react-hooks/exhaustive-deps

  const inquiryType = f.inquiryType || typeList[0];
  const productName = f.product || 'Mixed / not sure';
  const listText = () =>
    cart.length
      ? `\n${kind === 'SAMPLE' ? 'Samples requested for' : 'Designs / products'}:\n` +
        cart.map(x => `- ${x.code.replace(/^P:/, '')}${x.name ? ' (' + x.name + ')' : ''}${x.qty ? ': ' + x.qty + ' pairs' : ''}`).join('\n')
      : '';
  const summary = () =>
    `${kind === 'SAMPLE' ? 'Sample request' : 'Inquiry'} for ${s('company.name') || 'RS Vediq International'}\nName: ${f.name}\nCompany: ${f.company || '-'}\nEmail: ${f.email || '-'}\nPhone: ${f.phone || '-'}\nLocation: ${f.location || '-'}\nType: ${inquiryType}\nProducts: ${productName}\nQuantity: ${f.quantity || '-'} pairs\nMessage: ${f.message || '-'}${listText()}`;

  const submit = async e => {
    e.preventDefault();
    setErr('');
    if (!f.name.trim()) return setErr('Please enter your name.');
    if (!f.email.trim() && !f.phone.trim()) return setErr('Please add your email or phone number so we can reply.');
    if (f.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(f.email.trim())) return setErr('Please check your email address.');
    const text = summary();
    setSending(true);
    const body = {
      ...f, inquiryType, product: productName,
      kind: cart.length ? kind : 'QUOTE',
      items: cart.map(x => ({ code: x.code.startsWith('P:') ? null : x.code, name: x.name || null, qty: x.qty ? parseInt(String(x.qty).replace(/\D/g, ''), 10) || null : null }))
    };
    try {
      const data = await request('POST', '/api/public/enquiries', { body });
      setResult({ ref: data.reference || '', msg: s('contact.success') || data.message || 'Thank you! We will reply soon.', text });
      setState('sent');
      if (cart.length) clearCart();
    } catch (x) {
      if (x.status === 400 || x.status === 429) setErr(x.message || 'Please check the form.');
      else {
        setResult({ ref: '', msg: '', text });
        setState('offline');
      }
    } finally {
      setSending(false);
    }
  };

  const faq = sec('CONTACT_FAQ');
  const address = s('contact.address');
  return (
    <>
      <div className="band sky">
        <div className="wrap g2">
          <div>
            <h1>{s('contact.title')}</h1>
            <p className="lead">{s('contact.lead')}</p>
            {email && <p className="contact-line"><a href={'mailto:' + email}>{email}</a></p>}
            {phones.map(p => <p key={p} className="contact-line"><a href={'tel:' + tel(p)}>{p}</a></p>)}
            {s('contact.hours') && <p className="note">{s('contact.hours')}</p>}
            {address && <p className="note" style={{ whiteSpace: 'pre-line' }}>{address}</p>}
            <p style={{ marginTop: 18 }}><a className="btn ghost" href={'https://wa.me/' + whatsapp} target="_blank" rel="noopener">{t('Chat on WhatsApp')}</a></p>
            {s('contact.show_map') === 'true' && address && (
              <iframe className="map" title="Office location on Google Maps" loading="lazy" referrerPolicy="no-referrer-when-downgrade"
                src={'https://maps.google.com/maps?q=' + encodeURIComponent(address.replace(/\n/g, ', ')) + '&z=15&output=embed'} />
            )}
          </div>
          <div className="card">
            {state === 'sent' ? (
              <div className="sent show" aria-live="polite">
                <div className="ok-ic">✓</div>
                <h3>{t('Inquiry sent')}</h3>
                <p>{result.msg}</p>
                {result.ref && <p className="note">Your reference: {result.ref}</p>}
                <div className="row">
                  <a className="btn ghost" target="_blank" rel="noopener" href={'https://wa.me/' + whatsapp + '?text=' + encodeURIComponent(result.text + (result.ref ? '\nRef: ' + result.ref : ''))}>{t('Also send on WhatsApp')}</a>
                  <button className="btn ghost" type="button" onClick={() => { setF({ ...EMPTY }); setState('form'); setTimeout(() => nameRef.current?.focus(), 50); }}>{t('Send another')}</button>
                </div>
              </div>
            ) : (
              <form id="qf" noValidate onSubmit={submit}>
                {cart.length > 0 && (
                  <div className="full cartsum">
                    <b>{t(kind === 'SAMPLE' ? 'Samples of' : 'Quotation for')} {cart.length} {t('items')}</b>
                    <div className="imgs">
                      {cart.slice(0, 12).map(x => (x.img ? <img key={x.code} src={media(x.img)} alt={x.code} title={x.code.replace(/^P:/, '')} /> : <span key={x.code} className="tag">{x.code.startsWith('P:') ? x.name : x.code}</span>))}
                      {cart.length > 12 && <span className="note"> +{cart.length - 12}</span>}
                    </div>
                    <div className="row">
                      <button type="button" onClick={() => setCartOpen(true)}>{t('Edit list')}</button>
                      <button type="button" onClick={() => setKind(kind === 'SAMPLE' ? 'QUOTE' : 'SAMPLE')}>{kind === 'SAMPLE' ? t('Request quotation') : t('Request samples')}</button>
                    </div>
                  </div>
                )}
                <label><span>{t('Your name *')}</span><input ref={nameRef} value={f.name} onChange={set('name')} required autoComplete="name" maxLength={120} /></label>
                <label><span>{t('Company')}</span><input value={f.company} onChange={set('company')} autoComplete="organization" maxLength={150} /></label>
                <label><span>{t('Email')}</span><input type="email" value={f.email} onChange={set('email')} autoComplete="email" maxLength={150} /></label>
                <label><span>{t('Phone / WhatsApp')}</span><input type="tel" value={f.phone} onChange={set('phone')} autoComplete="tel" maxLength={30} /></label>
                <label><span>{t('Country / City')}</span><input value={f.location} onChange={set('location')} maxLength={150} /></label>
                <label><span>{t('Inquiry type')}</span>
                  <select value={inquiryType} onChange={set('inquiryType')}>{typeList.map(x => <option key={x}>{x}</option>)}</select>
                </label>
                <label><span>{t('Products')}</span>
                  <select value={productName} onChange={set('product')}>
                    {['Mixed / not sure', ...products.map(p => p.en)].map(x => <option key={x}>{x}</option>)}
                  </select>
                </label>
                <label><span>{t('Approx. quantity (pairs)')}</span><input value={f.quantity} onChange={set('quantity')} inputMode="numeric" maxLength={60} /></label>
                <label className="full"><span>{t('Message')}</span>
                  <textarea value={f.message} onChange={set('message')} maxLength={4000} placeholder="Design numbers (e.g. RSV-105), sizes, colours, packing, target price, delivery port…" />
                </label>
                <label className="hp" aria-hidden="true">Website<input tabIndex={-1} autoComplete="off" value={f.website} onChange={set('website')} /></label>
                <p className="form-err full" role="alert">{err}</p>
                <div className="full" style={{ gridColumn: '1/-1' }}>
                  <button className="btn" type="submit" disabled={sending}>{sending ? t('Sending…') : t('Send inquiry')}</button>
                </div>
              </form>
            )}
            {state === 'offline' && <Offline text={result.text} email={email} whatsapp={whatsapp} type={inquiryType} />}
          </div>
        </div>
      </div>
      {faq.length > 0 && (
        <div className="band grey">
          <div className="wrap">
            <h2>{s('contact.faq.title')}</h2>
            <div className="faq" style={{ marginTop: 18 }}>
              {faq.map((i, n) => <details key={n}><summary>{i.title}</summary><p>{i.body}</p></details>)}
            </div>
          </div>
        </div>
      )}
    </>
  );
}

/** Server not reachable: the visitor can still send the enquiry by email or WhatsApp. */
function Offline({ text, email, whatsapp, type }) {
  const { t } = useSite();
  const [copied, setCopied] = useState('');
  return (
    <div id="out" className="show" aria-live="polite">
      <p><b>We could not reach our server right now.</b> Your inquiry is ready — send it to us by email or WhatsApp:</p>
      <pre>{text}</pre>
      <div className="row">
        <a className="btn" href={'mailto:' + email + '?subject=' + encodeURIComponent('Socks inquiry – ' + type) + '&body=' + encodeURIComponent(text)}>{t('Send by email')}</a>
        <a className="btn ghost" target="_blank" rel="noopener" href={'https://wa.me/' + whatsapp + '?text=' + encodeURIComponent(text)}>{t('Send on WhatsApp')}</a>
        <button className="btn ghost" type="button" onClick={async () => { try { await navigator.clipboard.writeText(text); setCopied('Copied'); } catch { setCopied('Select the text above to copy'); } }}>
          {copied || t('Copy text')}
        </button>
      </div>
    </div>
  );
}
