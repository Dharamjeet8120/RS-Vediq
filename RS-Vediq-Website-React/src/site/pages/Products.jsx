import { useEffect, useMemo, useState } from 'react';
import { useSite } from '../SiteContext';
import { Link, navigate } from '../../lib/router';
import { Price, Specs, useDialog } from '../components/Common';

const COLOR = {
  black: '#1b1b1b', white: '#fff', grey: '#9aa0a6', gray: '#9aa0a6', navy: '#1f2f5c', blue: '#2f6fd0', red: '#c62f2f', maroon: '#7a1f2b',
  green: '#2f8a4c', olive: '#6b7a2f', yellow: '#f2c230', orange: '#f08a24', pink: '#ef7fb0', purple: '#7c4fc4', brown: '#7a5230',
  beige: '#e5d3b3', cream: '#f4ecd8', khaki: '#c3b091', teal: '#1f8a8a', sky: '#8cc4ef', mustard: '#d6a419', charcoal: '#3a3d42',
  peach: '#f6b99b', lavender: '#b9a7e3', mint: '#a6dcc0', wine: '#6d1f33', coffee: '#5a3d2b', tan: '#c9a06a'
};
const coloursOf = d =>
  String(d.colours || '')
    .toLowerCase()
    .split(/\s*(?:,|\/|&|\+|\band\b)\s*/)
    .map(x => x.trim())
    .filter(x => x && x.length < 24);

export default function Products({ openProduct }) {
  const { s, products, filters, t, media } = useSite();
  const [cur, setCur] = useState('All');
  const shown = products.filter(p => cur === 'All' || p.filters.includes(cur));
  const catalogue = s('catalogue.file');

  return (
    <>
      <div className="band sky">
        <div className="wrap">
          <h1>{s('products.title')}</h1>
          <p className="lead">{s('products.lead')}</p>
          {catalogue && (
            <p><a className="btn" href={media(catalogue)} target="_blank" rel="noopener">{s('catalogue.label') || 'Download catalogue'}</a></p>
          )}
          {filters.length > 1 && (
            <div className="chips" role="group" aria-label="Filter products">
              {filters.map(f => (
                <button key={f} className="chip" type="button" aria-pressed={f === cur} onClick={() => setCur(f)}>{f}</button>
              ))}
            </div>
          )}
          <div className="g3">
            {shown.map(p => (
              <article
                key={p.slug}
                className="card"
                tabIndex={0}
                role="button"
                aria-label={p.name + ' – details'}
                onClick={() => openProduct(p.slug)}
                onKeyDown={e => e.key === 'Enter' && openProduct(p.slug)}
              >
                {p.img && <img className={'ph' + (p.wide ? ' fit' : '')} src={media(p.img)} alt={p.name} loading="lazy" />}
                <h3>{p.name}</h3>
                <Price product={p} />
                {p.desc && <p>{p.desc}</p>}
                <div>{p.filters.map(x => <span className="tag" key={x}>{x}</span>)}</div>
                <Specs p={p} />
                <span className="view">
                  {t('View details')}
                  {p.gallery.length ? ` · ${p.gallery.length + 1} ${t('photos')}` : ''} →
                </span>
              </article>
            ))}
            {cur === 'All' && s('products.extra.title') && (
              <article className="card" style={{ background: 'var(--grey)' }}>
                <h3>{s('products.extra.title')}</h3>
                <p>{s('products.extra.body')}</p>
                <Link className="btn ghost" to="/contact">Ask for a quote</Link>
              </article>
            )}
          </div>
          {s('products.note') && <p className="note" style={{ marginTop: 18 }}>{s('products.note')}</p>}
        </div>
      </div>
      <DesignCatalogue />
    </>
  );
}

function DesignCatalogue() {
  const { s, designs, groups, t, media, inCart, addToCart, removeFromCart, toast } = useSite();
  const [group, setGroup] = useState('All');
  const [q, setQ] = useState('');
  const [colour, setColour] = useState('');
  const [open, setOpen] = useState(-1); // index in `designs` shown in the big viewer

  const g = group !== 'All' && !groups.includes(group) ? 'All' : group;
  const query = q.trim().toLowerCase();
  const matches = d =>
    (g === 'All' || d.group === g) &&
    (!colour || coloursOf(d).some(c => c.includes(colour))) &&
    (!query || [d.code, d.title, d.colours, d.group].join(' ').toLowerCase().includes(query));
  const visible = designs.map((d, i) => [d, i]).filter(([d]) => matches(d));

  const topColours = useMemo(() => {
    const cnt = {};
    designs.forEach(d => coloursOf(d).forEach(c => {
      const k = Object.keys(COLOR).find(x => c.includes(x)) || c;
      cnt[k] = (cnt[k] || 0) + 1;
    }));
    const top = Object.entries(cnt).sort((a, b) => b[1] - a[1]).slice(0, 14).map(x => x[0]);
    if (colour && !top.includes(colour)) top.push(colour);
    return top;
  }, [designs, colour]);

  if (!designs.length) return null;
  const toggle = d => {
    if (inCart(d.code)) {
      removeFromCart(d.code);
      toast('Removed from your enquiry list');
    } else addToCart({ code: d.code, name: d.title || d.group, img: d.img });
  };

  return (
    <div className="band grey" id="designs">
      <div className="wrap">
        <h2>{s('designs.title')}</h2>
        <p className="lead">{s('designs.lead')}</p>
        {groups.length > 1 && (
          <div className="chips" role="group" aria-label="Filter designs">
            {['All', ...groups].map(x => (
              <button key={x} className="chip" type="button" aria-pressed={x === g} onClick={() => setGroup(x)}>{x}</button>
            ))}
          </div>
        )}
        <div className="gtools">
          <input type="search" value={q} onChange={e => setQ(e.target.value)} placeholder={t('Search design no. or colour – e.g. RSV-105, navy')} aria-label="Search designs" />
          {topColours.length > 1 && (
            <div className="chips cols" role="group" aria-label="Filter by colour">
              <button className="chip" type="button" aria-pressed={!colour} onClick={() => setColour('')}>{t('All colours')}</button>
              {topColours.map(c => (
                <button key={c} className="chip" type="button" aria-pressed={c === colour} onClick={() => setColour(c)}>
                  <i className="dot" style={{ background: COLOR[c] || 'linear-gradient(135deg,#ddd,#888)' }} />
                  {c}
                </button>
              ))}
            </div>
          )}
        </div>
        <p className="note" aria-live="polite">{query || colour || g !== 'All' ? `${visible.length} ${t('designs')}` : ''}</p>
        <div className="gal">
          {visible.length ? (
            visible.map(([d, i]) => (
              <div className="gi" key={d.code}>
                <button type="button" onClick={() => setOpen(i)}>
                  <img src={media(d.img)} alt={`${d.title || d.group + ' socks'}, design ${d.code}`} loading="lazy" />
                  <span>{d.code} · {d.title || d.group}</span>
                </button>
                <button type="button" className={'add' + (inCart(d.code) ? ' in' : '')} aria-label={`Add design ${d.code} to enquiry list`} title={t('Add to enquiry list')} onClick={() => toggle(d)}>
                  {inCart(d.code) ? '✓' : '+'}
                </button>
              </div>
            ))
          ) : (
            <p className="note">
              No designs match.{' '}
              <button type="button" className="linkbtn" onClick={() => { setQ(''); setColour(''); setGroup('All'); }}>Show all designs</button>
            </p>
          )}
        </div>
        <p className="note" style={{ marginTop: 14 }}>{t('Tip: tap + on a design to add it to your enquiry list, then ask for a quotation or samples of all of them at once.')}</p>
      </div>
      <Lightbox index={open} order={visible.map(([, i]) => i)} onIndex={setOpen} />
    </div>
  );
}

function Lightbox({ index, order, onIndex }) {
  const { designs, media, inCart, addToCart, t } = useSite();
  const open = index >= 0;
  const close = () => onIndex(-1);
  const ref = useDialog(open, close);
  const step = k => {
    if (!order.length) return;
    const pos = order.indexOf(index);
    onIndex(order[(pos + k + order.length) % order.length]);
  };
  useEffect(() => {
    if (!open) return;
    const onKey = e => {
      if (e.key === 'ArrowRight') step(1);
      if (e.key === 'ArrowLeft') step(-1);
    };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  });
  if (!open) return null;
  const d = designs[index];
  return (
    <div id="lb" className="on" role="dialog" aria-modal="true" aria-label="Design preview" ref={ref} onClick={e => e.target === e.currentTarget && close()}>
      <button className="x" type="button" aria-label="Close" onClick={close}>×</button>
      <button className="nv pv" type="button" aria-label="Previous" onClick={() => step(-1)}>‹</button>
      <img src={media(d.img)} alt={'Design ' + d.code} />
      <button className="nv nx" type="button" aria-label="Next" onClick={() => step(1)}>›</button>
      <p className="lbcap">
        <span>{d.code + (d.title ? ' · ' + d.title : '') + (d.colours ? ' · ' + d.colours : '')}</span>
        <button type="button" className="linkbtn" onClick={() => addToCart({ code: d.code, name: d.title || d.group, img: d.img })}>
          {inCart(d.code) ? '✓ ' + t('Added to list ✓').replace(' ✓', '') : '+ ' + t('Add to enquiry list')}
        </button>
        <a href={'/contact?design=' + encodeURIComponent(d.code)} onClick={e => { e.preventDefault(); close(); navigate('/contact?design=' + encodeURIComponent(d.code)); }}>
          Enquire →
        </a>
      </p>
    </div>
  );
}
