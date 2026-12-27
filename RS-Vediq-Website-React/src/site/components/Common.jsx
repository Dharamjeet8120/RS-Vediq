/** Small pieces used on several website pages. */
import { useEffect, useRef } from 'react';
import { useSite } from '../SiteContext';
import { Link } from '../../lib/router';
import { safeLink, isExternal } from '../../lib/util';

export const money = (v, cur) =>
  v == null
    ? ''
    : (cur === 'USD' ? '$' : '₹') +
      Number(v).toLocaleString(cur === 'USD' ? 'en-US' : 'en-IN', { minimumFractionDigits: Number(v) % 1 ? 2 : 0, maximumFractionDigits: 2 });

/** Link typed in the admin panel: inside the site → router link, outside → new tab. */
export function SmartLink({ href, className, children, fallback = '/contact' }) {
  const to = safeLink(href) || fallback;
  if (isExternal(to))
    return (
      <a className={className} href={to} target="_blank" rel="noopener">
        {children}
      </a>
    );
  return (
    <Link className={className} to={to}>
      {children}
    </Link>
  );
}

/** Wholesale price — only for approved buyers. Others see a login button. */
export function Price({ product, big }) {
  const { prices, buyer, t, setAuthOpen } = useSite();
  const pr = prices?.approved && prices.prices?.[product.slug];
  if (pr && (pr.priceInr != null || pr.priceUsd != null)) {
    const main = pr.priceInr != null ? money(pr.priceInr, 'INR') : money(pr.priceUsd, 'USD');
    const extra = [pr.priceInr != null && pr.priceUsd != null ? 'Export ' + money(pr.priceUsd, 'USD') : '', pr.moq ? t('Min. order') + ': ' + pr.moq : '']
      .filter(Boolean)
      .join(' · ');
    return (
      <p className="price" style={big ? { fontSize: 26 } : undefined}>
        {main} <span style={{ fontSize: '.7em', fontWeight: 500 }}>/ {t(pr.unit || 'pair')}</span>
        {extra && <small>{extra}</small>}
      </p>
    );
  }
  if (!product.hasPrice) return null;
  if (buyer && prices && !prices.approved)
    return (
      <p className="note" style={{ margin: '0 0 10px' }}>
        🔒 {t('Price list after approval')}
      </p>
    );
  if (buyer) return null;
  return (
    <button
      type="button"
      className="pricelock"
      onClick={e => {
        e.stopPropagation();
        e.preventDefault();
        setAuthOpen(true);
      }}
    >
      🔒 {t('Log in for wholesale price')}
    </button>
  );
}

/** Material / sizes / packing list. */
export function Specs({ p }) {
  const { t } = useSite();
  return (
    <dl className="spec">
      {p.material && (
        <>
          <dt>{t('Material')}</dt>
          <dd>{p.material}</dd>
        </>
      )}
      {p.sizes && (
        <>
          <dt>{t('Sizes')}</dt>
          <dd>{p.sizes}</dd>
        </>
      )}
      {p.packing && (
        <>
          <dt>{t('Packing')}</dt>
          <dd>{p.packing}</dd>
        </>
      )}
    </dl>
  );
}

/** Close on Escape + keep focus inside the dialog while it is open. */
export function useDialog(open, onClose) {
  const ref = useRef(null);
  useEffect(() => {
    if (!open) return;
    const prev = document.activeElement;
    const onKey = e => e.key === 'Escape' && onClose();
    document.addEventListener('keydown', onKey);
    setTimeout(() => ref.current?.querySelector('.x, input, button')?.focus(), 30);
    return () => {
      document.removeEventListener('keydown', onKey);
      if (prev && prev.focus) prev.focus();
    };
  }, [open]); // eslint-disable-line react-hooks/exhaustive-deps
  return ref;
}

/** Fade-in for section headings as they scroll into view. */
export function Reveal({ className = 'head2', children }) {
  const ref = useRef(null);
  useEffect(() => {
    const el = ref.current;
    if (!el || !('IntersectionObserver' in window)) return;
    el.classList.add('reveal');
    const io = new IntersectionObserver(
      es =>
        es.forEach(e => {
          if (e.isIntersecting) {
            e.target.classList.add('in');
            io.unobserve(e.target);
          }
        }),
      { threshold: 0.12 }
    );
    io.observe(el);
    return () => io.disconnect();
  }, []);
  return (
    <div className={className} ref={ref}>
      {children}
    </div>
  );
}

/** Table that stacks into cards on phones (each cell shows its column name). */
export function StackTable({ head, rows, stack = true }) {
  return (
    <table className={stack ? 'stack' : undefined}>
      {head && (
        <thead>
          <tr>
            {head.map(h => (
              <th key={h}>{h}</th>
            ))}
          </tr>
        </thead>
      )}
      <tbody>
        {rows.map((r, i) => (
          <tr key={i}>
            {r.map((c, j) =>
              c && c.th ? (
                <th key={j}>{c.th}</th>
              ) : (
                <td key={j} data-l={head ? head[j] : undefined}>
                  {c}
                </td>
              )
            )}
          </tr>
        ))}
      </tbody>
    </table>
  );
}
