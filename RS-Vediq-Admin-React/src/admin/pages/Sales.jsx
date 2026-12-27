/** Sales: buyers (CRM), quotations and orders. */
import { useCallback, useEffect, useMemo, useState } from 'react';
import { useAdmin, AdminLink, PageHeader, Tabs, Search, Pager, Empty, Modal, Drawer, Field, Btn, Loading, Badge, fmtDay, fmtDate, ago, todayIso, parseItems, downloadResponse, useDebounced, useFormErrors } from '../ui';
import { Ic } from '../icons';
import { backendUrl } from '../../lib/api';

const CUR_SYM = { INR: '₹', USD: '$', EUR: '€', GBP: '£', AED: 'AED ' };
export const money = (v, cur = 'INR') =>
  (CUR_SYM[cur] || cur + ' ') + Number(v || 0).toLocaleString(cur === 'INR' ? 'en-IN' : 'en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
const QSTATUS = { DRAFT: 'Draft', SENT: 'Sent', ACCEPTED: 'Accepted', REJECTED: 'Rejected', EXPIRED: 'Expired' };
const OSTATUS = { SAMPLE: 'Sample stage', CONFIRMED: 'Confirmed', IN_PRODUCTION: 'In production', QUALITY_CHECK: 'Quality check', PACKED: 'Packed', DISPATCHED: 'Dispatched', DELIVERED: 'Delivered', CANCELLED: 'Cancelled' };
const BSTATUS = { PENDING: 'Waiting approval', APPROVED: 'Approved', LEAD: 'Lead', BLOCKED: 'Blocked' };
const SBadge = ({ map, s, prefix }) => <span className={'badge ' + prefix + s}>{map[s] || s}</span>;

/** Copy / WhatsApp / open buttons for a link the buyer should get. */
function ShareBox({ url, text }) {
  const { toast } = useAdmin();
  const copy = async () => { try { await navigator.clipboard.writeText(url); toast('Link copied'); } catch { window.prompt('Copy this link:', url); } };
  return (
    <div className="share">
      <input className="input" value={url} readOnly onFocus={e => e.target.select()} />
      <button type="button" className="btn sm" onClick={copy}><Ic name="copy" /> Copy link</button>
      <a className="btn sm" target="_blank" rel="noopener" href={'https://wa.me/?text=' + encodeURIComponent(text + ' ' + url)}><Ic name="wa" /> WhatsApp</a>
      <a className="btn sm" target="_blank" rel="noopener" href={url}><Ic name="ext" /> Open</a>
    </div>
  );
}

/** Line items for quotations and orders. */
function ItemsEditor({ rows, setRows, currency }) {
  const amount = r => (Number(r.qty) || 0) * (Number(r.rate) || 0);
  const upd = (i, k, v) => setRows(rs => rs.map((r, j) => (j === i ? { ...r, [k]: v } : r)));
  return (
    <>
      <div className="tbl-wrap">
        <table className="tbl items-ed">
          <thead><tr><th>Design / code</th><th>Description *</th><th>Qty</th><th>Unit</th><th>Rate</th><th className="r">Amount</th><th /></tr></thead>
          <tbody>
            {rows.map((r, i) => (
              <tr key={r.key}>
                <td><input className="input" value={r.code} placeholder="RSV-105" style={{ width: 110 }} onChange={e => upd(i, 'code', e.target.value)} /></td>
                <td><input className="input" value={r.description} placeholder="Ankle socks, combed cotton" onChange={e => upd(i, 'description', e.target.value)} /></td>
                <td><input className="input" type="number" min="0" step="any" value={r.qty} style={{ width: 96 }} onChange={e => upd(i, 'qty', e.target.value)} /></td>
                <td><input className="input" value={r.unit} style={{ width: 80 }} onChange={e => upd(i, 'unit', e.target.value)} /></td>
                <td><input className="input" type="number" min="0" step="any" value={r.rate} style={{ width: 100 }} onChange={e => upd(i, 'rate', e.target.value)} /></td>
                <td className="r nowrap">{money(amount(r), currency)}</td>
                <td><button type="button" className="btn icon ghost danger" title="Remove" onClick={() => setRows(rs => (rs.length > 1 ? rs.filter((_, j) => j !== i) : [newRow()]))}><Ic name="x" /></button></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <button type="button" className="btn sm" style={{ marginTop: 8 }} onClick={() => setRows(rs => [...rs, newRow()])}><Ic name="plus" /> Add line</button>
    </>
  );
}
let rowKey = 0;
const newRow = (i = {}) => ({ key: ++rowKey, code: i.code || '', description: i.description || '', qty: i.qty ?? '', unit: i.unit || 'pairs', rate: i.rate ?? '' });
const toRows = items => (items.length ? items : [{}]).map(newRow);
const cleanRows = rows =>
  rows
    .filter(r => String(r.description).trim() || String(r.code).trim())
    .map(r => ({
      code: String(r.code).trim() || null, description: String(r.description).trim() || String(r.code).trim(), unit: String(r.unit || '').trim() || null,
      qty: r.qty === '' ? null : Number(r.qty), rate: r.rate === '' ? null : Number(r.rate)
    }));
const subtotal = rows => rows.reduce((a, r) => a + (Number(r.qty) || 0) * (Number(r.rate) || 0), 0);

/** Paged list with status tabs + search; the API answers { page, counts } or a plain page. */
function useStatusList(url) {
  const { api, fail } = useAdmin();
  const [status, setStatus] = useState('');
  const [q, setQ] = useState('');
  const dq = useDebounced(q);
  const [page, setPage] = useState(0);
  const [res, setRes] = useState(null);
  const load = useCallback(() => api('GET', `${url}?page=${page}&status=${status}&q=${encodeURIComponent(dq)}`).then(setRes, fail), [api, fail, url, page, status, dq]);
  useEffect(() => { load(); }, [load]);
  useEffect(() => { setPage(0); }, [status, dq]);
  const data = res && (typeof res.page === 'object' ? res.page : res);
  return { status, setStatus, q, setQ, setPage, data, counts: res?.counts, load };
}
const tabsFrom = (map, counts) => {
  const total = counts ? Object.values(counts).reduce((a, b) => a + b, 0) : null;
  return [['', 'All', total], ...Object.entries(map).map(([k, v]) => [k, v, counts ? counts[k] || 0 : null])];
};

// ================================================================ quotations
export function Quotations({ query }) {
  const { api, fail } = useAdmin();
  const L = useStatusList('/api/admin/quotations');
  const [editing, setEditing] = useState(undefined);
  useEffect(() => {
    const enq = query.get('enquiry'), open = query.get('open');
    if (enq) api('GET', '/api/admin/quotations/draft?enquiryId=' + enq).then(d => setEditing({ ...d, status: 'DRAFT' }), fail);
    else if (open) api('GET', '/api/admin/quotations/' + open).then(setEditing, fail);
  }, [query.toString()]); // eslint-disable-line react-hooks/exhaustive-deps
  const open = async id => { try { setEditing(await api('GET', '/api/admin/quotations/' + id)); } catch (e) { fail(e); } };
  const rows = L.data?.content || [];
  return (
    <>
      <PageHeader title="Quotations" sub="Price offers for buyers. Share the link — the buyer can print it as PDF and accept online."
        actions={<button className="btn pri" onClick={() => setEditing(null)}><Ic name="plus" /> New quotation</button>} />
      <Tabs items={tabsFrom(QSTATUS, null)} value={L.status} onChange={L.setStatus} />
      <div className="toolbar"><Search value={L.q} onChange={L.setQ} placeholder="Search number, buyer, company" /></div>
      <div className="card">
        <div className="tbl-wrap">
          {!L.data ? <Loading /> : rows.length ? (
            <table className="tbl">
              <thead><tr><th>Number</th><th>Date</th><th>Buyer</th><th className="r">Total</th><th>Valid until</th><th>Status</th></tr></thead>
              <tbody>
                {rows.map(x => (
                  <tr key={x.id} className="click" onClick={() => open(x.id)}>
                    <td><b>{x.number || '—'}</b></td>
                    <td className="small">{fmtDay(x.createdAt)}</td>
                    <td><b>{x.buyerName}</b>{x.buyerCompany && <div className="small muted">{x.buyerCompany}</div>}</td>
                    <td className="r nowrap"><b>{money(x.total, x.currency)}</b></td>
                    <td className="small">{x.validUntil ? fmtDay(x.validUntil) : '—'}</td>
                    <td><SBadge map={QSTATUS} s={x.status} prefix="q-" /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          ) : <Empty icon="file">No quotations yet. Open an enquiry and press “Create quotation”, or start a new one.</Empty>}
        </div>
        <Pager data={L.data} onPage={L.setPage} />
      </div>
      {editing !== undefined && <QuotationEditor key={editing?.id ?? 'new'} qt={editing} onClose={() => setEditing(undefined)} onSaved={L.load} onOpen={setEditing} />}
    </>
  );
}

function QuotationEditor({ qt: initial, onClose, onSaved, onOpen }) {
  const { api, toast, fail, confirm } = useAdmin();
  const isNew = !initial || !initial.id;
  const [qt, setQt] = useState({ currency: 'INR', taxPct: 5, discountPct: 0, shipping: 0, priceTerms: 'Ex-works', validUntil: todayIso(15), terms: null, status: 'DRAFT', ...(initial || {}) });
  const [rows, setRows] = useState(() => toRows(parseItems(qt.items)));
  const [order, setOrder] = useState(null);
  const [errors, showErrors, setErrors] = useFormErrors();
  // default terms from Website texts → Documents
  useEffect(() => {
    if (!isNew || qt.terms != null) return;
    api('GET', '/api/admin/settings').then(all => setQt(q => ({ ...q, terms: q.terms ?? ((all.find(s => s.key === 'quote.default_terms') || {}).value || '') })), () => setQt(q => ({ ...q, terms: '' })));
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  const set = k => e => setQt({ ...qt, [k]: e.target.value });
  const cur = qt.currency;
  const sub = subtotal(rows), disc = (sub * (Number(qt.discountPct) || 0)) / 100, after = sub - disc;
  const tax = (after * (Number(qt.taxPct) || 0)) / 100, ship = Number(qt.shipping) || 0;
  const link = qt.publicToken ? backendUrl('/quote/' + qt.publicToken) : '';

  const save = async () => {
    const items = cleanRows(rows);
    if (!String(qt.buyerName || '').trim()) return setErrors({ buyerName: 'Buyer name is required' });
    if (!items.length) return toast('Add at least one item', 'err');
    const body = {
      buyerId: qt.buyerId || null, enquiryId: qt.enquiryId || null, buyerName: qt.buyerName.trim(), buyerCompany: qt.buyerCompany, buyerEmail: (qt.buyerEmail || '').trim() || null,
      buyerPhone: qt.buyerPhone, buyerAddress: qt.buyerAddress, currency: cur, items, discountPct: Number(qt.discountPct) || 0, taxPct: Number(qt.taxPct) || 0,
      shipping: ship, priceTerms: qt.priceTerms, terms: qt.terms || '', validUntil: qt.validUntil || null, status: qt.status
    };
    try {
      const saved = await api(isNew ? 'POST' : 'PUT', isNew ? '/api/admin/quotations' : '/api/admin/quotations/' + qt.id, body);
      toast(isNew ? `Quotation ${saved.number} created` : 'Quotation saved');
      onSaved();
      if (isNew) onOpen(saved); else onClose();
    } catch (e) { showErrors(e); }
  };
  const del = async () => {
    if (!(await confirm(`Delete quotation ${qt.number}?`, { danger: true, ok: 'Delete' }))) return;
    try { await api('DELETE', '/api/admin/quotations/' + qt.id); toast('Deleted'); onClose(); onSaved(); } catch (e) { fail(e); }
  };
  const duplicate = async () => {
    try { const c = await api('POST', `/api/admin/quotations/${qt.id}/duplicate`); toast('Copy created: ' + c.number); onSaved(); onOpen(c); } catch (e) { fail(e); }
  };
  const makeOrder = async () => { try { setOrder(await api('GET', '/api/admin/orders/draft?quotationId=' + qt.id)); } catch (e) { fail(e); } };

  if (order) return <OrderEditor order={order} onClose={onClose} onSaved={() => {}} />;
  return (
    <Modal title={isNew ? 'New quotation' : 'Quotation ' + qt.number} size="wide" onClose={onClose}
      footer={<>
        {!isNew && <>
          <button className="btn danger" onClick={del} aria-label="Delete"><Ic name="trash" /></button>
          <Btn onClick={duplicate}><Ic name="copy" /> Duplicate</Btn>
          {qt.status === 'ACCEPTED' && <Btn className="gold" onClick={makeOrder}><Ic name="box" /> Create order</Btn>}
        </>}
        <span style={{ flex: 1 }} />
        <button className="btn" onClick={onClose}>Close</button>
        <Btn className="pri" onClick={save}>{isNew ? 'Create quotation' : 'Save'}</Btn>
      </>}>
      {link && <Field label="Share with the buyer" help="Mark it as “Sent” so the buyer can accept it online."><ShareBox url={link} text={`Quotation ${qt.number} from RS Vediq International:`} /></Field>}
      <div className="grid3">
        <Field label="Buyer name *" error={errors.buyerName}><input className="input" maxLength={120} value={qt.buyerName || ''} onChange={set('buyerName')} /></Field>
        <Field label="Company"><input className="input" value={qt.buyerCompany || ''} onChange={set('buyerCompany')} /></Field>
        <Field label="Email" error={errors.buyerEmail}><input className="input" type="email" value={qt.buyerEmail || ''} onChange={set('buyerEmail')} /></Field>
      </div>
      <div className="grid3">
        <Field label="Phone"><input className="input" value={qt.buyerPhone || ''} onChange={set('buyerPhone')} /></Field>
        <Field label="Address / city"><input className="input" value={qt.buyerAddress || ''} onChange={set('buyerAddress')} /></Field>
        <Field label="Status">
          <select className="input" value={qt.status} onChange={set('status')}>{Object.entries(QSTATUS).map(([k, v]) => <option key={k} value={k}>{v}</option>)}</select>
        </Field>
      </div>
      <div className="lbl" style={{ margin: '6px 0 8px' }}>Items</div>
      <ItemsEditor rows={rows} setRows={setRows} currency={cur} />
      <div className="grid2" style={{ marginTop: 16, alignItems: 'start' }}>
        <div>
          <div className="grid3">
            <Field label="Currency"><select className="input" value={cur} onChange={set('currency')}>{Object.keys(CUR_SYM).map(c => <option key={c}>{c}</option>)}</select></Field>
            <Field label="Price terms">
              <input className="input" list="pt" value={qt.priceTerms || ''} onChange={set('priceTerms')} />
              <datalist id="pt"><option>Ex-works</option><option>EXW</option><option>FOB</option><option>CIF</option><option>CFR</option><option>Door delivery</option></datalist>
            </Field>
            <Field label="Valid until"><input className="input" type="date" value={qt.validUntil || ''} onChange={set('validUntil')} /></Field>
          </div>
          <div className="grid3">
            <Field label="Discount %"><input className="input" type="number" min="0" step="any" value={qt.discountPct ?? 0} onChange={set('discountPct')} /></Field>
            <Field label="GST / tax %"><input className="input" type="number" min="0" step="any" value={qt.taxPct ?? 0} onChange={set('taxPct')} /></Field>
            <Field label="Freight"><input className="input" type="number" min="0" step="any" value={qt.shipping ?? 0} onChange={set('shipping')} /></Field>
          </div>
          <Field label="Terms & notes"><textarea className="input" rows={4} value={qt.terms || ''} onChange={set('terms')} /></Field>
        </div>
        <div className="totbox">
          <div className="kvt">
            <span>Subtotal</span><b>{money(sub, cur)}</b>
            {disc > 0 && <><span>Discount</span><b>− {money(disc, cur)}</b></>}
            {tax > 0 && <><span>GST / tax</span><b>{money(tax, cur)}</b></>}
            {ship > 0 && <><span>Freight</span><b>{money(ship, cur)}</b></>}
            <span className="g">Total</span><b className="g">{money(after + tax + ship, cur)}</b>
          </div>
        </div>
      </div>
    </Modal>
  );
}

// ================================================================ orders
export function Orders({ query }) {
  const { api, fail } = useAdmin();
  const L = useStatusList('/api/admin/orders');
  const [editing, setEditing] = useState(undefined);
  useEffect(() => { const id = query.get('open'); if (id) api('GET', '/api/admin/orders/' + id).then(setEditing, fail); }, [query.toString()]); // eslint-disable-line react-hooks/exhaustive-deps
  const open = async id => { try { setEditing(await api('GET', '/api/admin/orders/' + id)); } catch (e) { fail(e); } };
  const rows = L.data?.content || [];
  return (
    <>
      <PageHeader title="Orders" sub="Confirmed orders from sample to delivery. Share the tracking link with the buyer."
        actions={<button className="btn pri" onClick={() => setEditing(null)}><Ic name="plus" /> New order</button>} />
      <Tabs items={tabsFrom(OSTATUS, L.counts || {})} value={L.status} onChange={L.setStatus} />
      <div className="toolbar"><Search value={L.q} onChange={L.setQ} placeholder="Search order no., buyer, tracking no." /></div>
      <div className="card">
        <div className="tbl-wrap">
          {!L.data ? <Loading /> : rows.length ? (
            <table className="tbl">
              <thead><tr><th>Order</th><th>Buyer</th><th className="r">Amount</th><th>Paid</th><th>Dispatch</th><th>Status</th></tr></thead>
              <tbody>
                {rows.map(x => {
                  const due = Number(x.amount) - Number(x.amountPaid);
                  return (
                    <tr key={x.id} className="click" onClick={() => open(x.id)}>
                      <td><b>{x.number || '—'}</b><div className="small faint">{x.orderDate ? fmtDay(x.orderDate) : ''}</div></td>
                      <td><b>{x.buyerName}</b>{x.buyerCompany && <div className="small muted">{x.buyerCompany}</div>}</td>
                      <td className="r nowrap"><b>{money(x.amount, x.currency)}</b></td>
                      <td className="small">{due <= 0 && Number(x.amount) > 0 ? <span className="badge b-on">Paid</span> : Number(x.amountPaid) > 0 ? money(x.amountPaid, x.currency) : <span className="faint">—</span>}</td>
                      <td className="small">{x.dispatchedOn ? 'Sent ' + fmtDay(x.dispatchedOn) : x.expectedDispatch ? 'Expected ' + fmtDay(x.expectedDispatch) : '—'}</td>
                      <td><SBadge map={OSTATUS} s={x.status} prefix="o-" /></td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          ) : <Empty icon="box">No orders yet. Create one from an accepted quotation, or press “New order”.</Empty>}
        </div>
        <Pager data={L.data} onPage={L.setPage} />
      </div>
      {editing !== undefined && <OrderEditor order={editing} onClose={() => setEditing(undefined)} onSaved={L.load} />}
    </>
  );
}

function OrderEditor({ order, onClose, onSaved }) {
  const { api, toast, fail, confirm } = useAdmin();
  const isNew = !order || !order.id;
  const [o, setO] = useState({ currency: 'INR', status: 'CONFIRMED', orderDate: todayIso(), amountPaid: 0, ...(order || {}), statusNote: '' });
  const [rows, setRows] = useState(() => toRows(parseItems(o.items)));
  const [errors, showErrors, setErrors] = useFormErrors();
  const history = parseItems(o.history);
  const link = o.publicToken ? backendUrl('/track/' + o.publicToken) : '';
  const set = k => e => setO({ ...o, [k]: e.target.value });
  const s = k => o[k] ?? '';

  const save = async () => {
    if (!String(o.buyerName || '').trim()) return setErrors({ buyerName: 'Buyer name is required' });
    const body = {
      buyerId: o.buyerId || null, quotationId: o.quotationId || null, buyerName: o.buyerName.trim(), buyerCompany: o.buyerCompany, buyerEmail: (o.buyerEmail || '').trim() || null,
      buyerPhone: o.buyerPhone, shipTo: o.shipTo, items: cleanRows(rows), currency: o.currency, amount: o.amount === '' || o.amount == null ? null : Number(o.amount),
      amountPaid: Number(o.amountPaid) || 0, status: o.status, statusNote: o.statusNote, orderDate: o.orderDate || null, expectedDispatch: o.expectedDispatch || null,
      dispatchedOn: o.dispatchedOn || null, transporter: o.transporter, trackingNumber: o.trackingNumber, trackingUrl: (o.trackingUrl || '').trim() || null, buyerNote: o.buyerNote, notes: o.notes
    };
    try {
      const saved = await api(isNew ? 'POST' : 'PUT', isNew ? '/api/admin/orders' : '/api/admin/orders/' + o.id, body);
      toast(isNew ? `Order ${saved.number} created` : 'Order saved');
      onSaved();
      if (isNew) setO({ ...saved, statusNote: '' });
      else onClose();
    } catch (e) { showErrors(e); }
  };
  const del = async () => {
    if (!(await confirm(`Delete order ${o.number}?`, { danger: true, ok: 'Delete' }))) return;
    try { await api('DELETE', '/api/admin/orders/' + o.id); toast('Deleted'); onClose(); onSaved(); } catch (e) { fail(e); }
  };
  const newMode = isNew && !o.id;
  return (
    <Modal title={newMode ? 'New order' : 'Order ' + o.number} size="wide" onClose={onClose}
      footer={<>{!newMode && <button className="btn danger" onClick={del} aria-label="Delete"><Ic name="trash" /></button>}<span style={{ flex: 1 }} />
        <button className="btn" onClick={onClose}>Close</button><Btn className="pri" onClick={save}>{newMode ? 'Create order' : 'Save'}</Btn></>}>
      {link && <Field label="Tracking link for the buyer"><ShareBox url={link} text={`Track your order ${o.number}:`} /></Field>}
      <div className="grid3">
        <Field label="Buyer name *" error={errors.buyerName}><input className="input" value={s('buyerName')} onChange={set('buyerName')} /></Field>
        <Field label="Company"><input className="input" value={s('buyerCompany')} onChange={set('buyerCompany')} /></Field>
        <Field label="Email" error={errors.buyerEmail}><input className="input" type="email" value={s('buyerEmail')} onChange={set('buyerEmail')} /></Field>
      </div>
      <div className="grid3">
        <Field label="Phone"><input className="input" value={s('buyerPhone')} onChange={set('buyerPhone')} /></Field>
        <Field label="Ship to"><input className="input" value={s('shipTo')} onChange={set('shipTo')} /></Field>
        <Field label="Order date"><input className="input" type="date" value={s('orderDate')} onChange={set('orderDate')} /></Field>
      </div>
      <div className="lbl" style={{ margin: '6px 0 8px' }}>Items</div>
      <ItemsEditor rows={rows} setRows={setRows} currency={o.currency} />
      <div className="grid3" style={{ marginTop: 14 }}>
        <Field label="Currency"><select className="input" value={o.currency} onChange={set('currency')}>{Object.keys(CUR_SYM).map(c => <option key={c}>{c}</option>)}</select></Field>
        <Field label="Order amount"><input className="input" type="number" min="0" step="any" placeholder={'auto: ' + money(subtotal(rows), o.currency)} value={s('amount')} onChange={set('amount')} /></Field>
        <Field label="Amount received"><input className="input" type="number" min="0" step="any" value={s('amountPaid')} onChange={set('amountPaid')} /></Field>
      </div>
      <div className="card" style={{ padding: 14, margin: '6px 0 14px', background: '#fafbfd' }}>
        <div className="grid3">
          <Field label="Status"><select className="input" value={o.status} onChange={set('status')}>{Object.entries(OSTATUS).map(([k, v]) => <option key={k} value={k}>{v}</option>)}</select></Field>
          <Field label="Note for this status (buyer sees it)"><input className="input" maxLength={300} placeholder="e.g. 60% knitted" value={o.statusNote} onChange={set('statusNote')} /></Field>
          <Field label="Expected dispatch"><input className="input" type="date" value={s('expectedDispatch')} onChange={set('expectedDispatch')} /></Field>
        </div>
        <div className="grid3">
          <Field label="Dispatched on"><input className="input" type="date" value={s('dispatchedOn')} onChange={set('dispatchedOn')} /></Field>
          <Field label="Transporter / courier"><input className="input" value={s('transporter')} onChange={set('transporter')} /></Field>
          <Field label="Tracking / LR / BL no."><input className="input" value={s('trackingNumber')} onChange={set('trackingNumber')} /></Field>
        </div>
        <Field label="Tracking website link" error={errors.trackingUrl}><input className="input" placeholder="https://…" value={s('trackingUrl')} onChange={set('trackingUrl')} /></Field>
      </div>
      <div className="grid2">
        <Field label="Message for the buyer (tracking page)"><textarea className="input" rows={3} value={s('buyerNote')} onChange={set('buyerNote')} /></Field>
        <Field label="Internal notes"><textarea className="input" rows={3} value={s('notes')} onChange={set('notes')} /></Field>
      </div>
      {history.length > 0 && (
        <>
          <div className="lbl">History</div>
          <ol className="hist">
            {history.map((h, i) => <li key={i}><b>{h.label}</b> <span className="faint small">{fmtDate(h.at)}</span>{h.note && <div className="small muted">{h.note}</div>}</li>)}
          </ol>
        </>
      )}
    </Modal>
  );
}

// ================================================================ buyers (CRM)
export function Buyers({ query }) {
  const { api, toast, fail, refreshCounts } = useAdmin();
  const L = useStatusList('/api/admin/buyers');
  const [card, setCard] = useState(null);
  const [editing, setEditing] = useState(undefined);
  useEffect(() => { const st = query.get('status'); if (st) L.setStatus(st); }, []); // eslint-disable-line react-hooks/exhaustive-deps
  const approve = async b => {
    try { await api('PUT', '/api/admin/buyers/' + b.id, { ...b, status: 'APPROVED', password: null }); toast(b.name + ' approved — they can now see prices'); L.load(); refreshCounts(); } catch (e) { fail(e); }
  };
  const exportCsv = async () => {
    try { await downloadResponse(await api('GET', '/api/admin/buyers/export', undefined, { raw: true }), `buyers-${todayIso()}.csv`); } catch (e) { fail(e); }
  };
  const rows = L.data?.content || [];
  return (
    <>
      <PageHeader title="Buyers" sub="Everyone who enquired or registered. Approve registrations so they can see wholesale prices."
        actions={<><Btn onClick={exportCsv}><Ic name="download" /> Export CSV</Btn><button className="btn pri" onClick={() => setEditing(null)}><Ic name="plus" /> Add buyer</button></>} />
      <Tabs items={tabsFrom(BSTATUS, L.counts || {})} value={L.status} onChange={L.setStatus} />
      <div className="toolbar"><Search value={L.q} onChange={L.setQ} placeholder="Search name, company, email, phone, tag" /></div>
      <div className="card">
        <div className="tbl-wrap">
          {!L.data ? <Loading /> : rows.length ? (
            <table className="tbl">
              <thead><tr><th>Buyer</th><th>Contact</th><th>Location</th><th>Tags</th><th>Login</th><th>Status</th><th /></tr></thead>
              <tbody>
                {rows.map(b => (
                  <tr key={b.id} className="click" onClick={e => !e.target.closest('[data-approve]') && setCard(b.id)}>
                    <td><b>{b.name}</b>{b.company && <div className="small muted">{b.company}</div>}</td>
                    <td className="small">{b.email}<br />{b.phone}</td>
                    <td className="small">{b.location || '—'}</td>
                    <td>{(b.tags || '').split(',').map(t => t.trim()).filter(Boolean).map(t => <span className="tag" key={t}>{t}</span>)}</td>
                    <td className="small">{b.hasLogin ? (b.lastLoginAt ? ago(b.lastLoginAt) : 'Never') : <span className="faint">No account</span>}</td>
                    <td><SBadge map={BSTATUS} s={b.status} prefix="bs-" /></td>
                    <td>{b.status === 'PENDING' && <Btn className="sm pri" data-approve onClick={() => approve(b)}><Ic name="check" /> Approve</Btn>}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          ) : <Empty icon="users">No buyers here yet. Every website enquiry adds the buyer automatically.</Empty>}
        </div>
        <Pager data={L.data} onPage={L.setPage} />
      </div>
      {card && <BuyerCard id={card} onClose={() => setCard(null)} onEdit={b => { setCard(null); setEditing(b); }} onChanged={L.load} />}
      {editing !== undefined && <BuyerForm buyer={editing} onClose={() => setEditing(undefined)} onSaved={() => { L.load(); refreshCounts(); }} />}
    </>
  );
}

export function BuyerCard({ id, onClose, onEdit, onChanged }) {
  const { api, toast, fail, confirm } = useAdmin();
  const [d, setD] = useState(null);
  useEffect(() => { api('GET', '/api/admin/buyers/' + id).then(setD, e => { fail(e); onClose(); }); }, [id]); // eslint-disable-line react-hooks/exhaustive-deps
  const list = useMemo(() => (rows, empty, fn) => (rows.length ? rows.map(fn) : <p className="faint small">{empty}</p>), []);
  if (!d) return null;
  const b = d.buyer, phone = (b.phone || '').replace(/\D/g, ''), wa = phone ? (phone.length === 10 ? '91' + phone : phone) : '';
  const del = async () => {
    if (!(await confirm(<>Delete buyer <b>{b.name}</b>? Their enquiries, quotations and orders stay.</>, { danger: true, ok: 'Delete' }))) return;
    try { await api('DELETE', '/api/admin/buyers/' + b.id); toast('Deleted'); onClose(); onChanged && onChanged(); } catch (e) { fail(e); }
  };
  return (
    <Drawer title={b.name} onClose={onClose} footer={<>
      {onEdit && <button className="btn pri" onClick={() => onEdit(b)}><Ic name="edit" /> Edit</button>}
      <a className="btn" href={'mailto:' + b.email} aria-label="Email"><Ic name="mail" /></a>
      {wa && <a className="btn" target="_blank" rel="noopener" href={'https://wa.me/' + wa} aria-label="WhatsApp"><Ic name="wa" /></a>}
      <span style={{ flex: 1 }} />
      <button className="btn danger" onClick={del} aria-label="Delete"><Ic name="trash" /></button>
    </>}>
      <div style={{ marginBottom: 12 }}><SBadge map={BSTATUS} s={b.status} prefix="bs-" /> {b.company && <span className="muted">· {b.company}</span>}</div>
      <dl className="kv">
        <dt>Email</dt><dd><a href={'mailto:' + b.email}>{b.email}</a></dd>
        <dt>Phone</dt><dd>{b.phone || '—'}</dd>
        <dt>Location</dt><dd>{b.location || '—'}</dd>
        <dt>GST</dt><dd>{b.gstNumber || '—'}</dd>
        <dt>Address</dt><dd>{b.address || '—'}</dd>
        <dt>Tags</dt><dd>{b.tags || '—'}</dd>
        <dt>Since</dt><dd>{fmtDay(b.createdAt)}</dd>
      </dl>
      {b.notes && <div className="msgbox">{b.notes}</div>}
      <div className="lbl">Enquiries ({d.enquiries.length})</div>
      {list(d.enquiries, 'None', e => (
        <AdminLink key={e.id} className="list-row" to={'enquiries?open=' + e.id} onClick={onClose}>
          <div className="tx">{e.type} · {e.product}<div className="small faint">{fmtDay(e.createdAt)}</div></div><Badge s={e.status} />
        </AdminLink>
      ))}
      <div className="lbl" style={{ marginTop: 14 }}>Quotations ({d.quotations.length})</div>
      {list(d.quotations, 'None', x => (
        <AdminLink key={x.id} className="list-row" to={'quotations?open=' + x.id} onClick={onClose}>
          <div className="tx"><b>{x.number}</b> · {money(x.total, x.currency)}<div className="small faint">{fmtDay(x.createdAt)}</div></div><SBadge map={QSTATUS} s={x.status} prefix="q-" />
        </AdminLink>
      ))}
      <div className="lbl" style={{ marginTop: 14 }}>Orders ({d.orders.length})</div>
      {list(d.orders, 'None', x => (
        <AdminLink key={x.id} className="list-row" to={'orders?open=' + x.id} onClick={onClose}>
          <div className="tx"><b>{x.number}</b> · {money(x.amount, x.currency)}<div className="small faint">{fmtDay(x.createdAt)}</div></div><SBadge map={OSTATUS} s={x.status} prefix="o-" />
        </AdminLink>
      ))}
    </Drawer>
  );
}

function BuyerForm({ buyer, onClose, onSaved }) {
  const { api, toast } = useAdmin();
  const isNew = !buyer;
  const b = buyer || { status: 'LEAD' };
  const [f, setF] = useState({
    name: b.name || '', company: b.company || '', email: b.email || '', phone: b.phone || '', location: b.location || '', gstNumber: b.gstNumber || '',
    address: b.address || '', status: b.status, tags: b.tags || '', notes: b.notes || '', password: ''
  });
  const [errors, showErrors] = useFormErrors();
  const set = k => e => setF({ ...f, [k]: e.target.value });
  const save = async () => {
    try {
      await api(isNew ? 'POST' : 'PUT', isNew ? '/api/admin/buyers' : '/api/admin/buyers/' + b.id, { ...f, name: f.name.trim(), email: f.email.trim(), password: f.password || null });
      toast('Buyer saved');
      onClose();
      onSaved();
    } catch (e) { showErrors(e); }
  };
  return (
    <Modal title={isNew ? 'Add buyer' : 'Edit buyer'} onClose={onClose} footer={<><button className="btn" onClick={onClose}>Cancel</button><Btn className="pri" onClick={save}>Save</Btn></>}>
      <form autoComplete="off" onSubmit={e => e.preventDefault()}>
        <div className="grid2">
          <Field label="Name *" error={errors.name}><input className="input" value={f.name} onChange={set('name')} /></Field>
          <Field label="Company"><input className="input" value={f.company} onChange={set('company')} /></Field>
          <Field label="Email *" error={errors.email}><input className="input" type="email" value={f.email} onChange={set('email')} /></Field>
          <Field label="Phone / WhatsApp"><input className="input" value={f.phone} onChange={set('phone')} /></Field>
          <Field label="Location"><input className="input" value={f.location} onChange={set('location')} /></Field>
          <Field label="GST number"><input className="input" value={f.gstNumber} onChange={set('gstNumber')} /></Field>
        </div>
        <Field label="Address"><textarea className="input" rows={2} value={f.address} onChange={set('address')} /></Field>
        <div className="grid2">
          <Field label="Status" help="Approved = can log in and see prices.">
            <select className="input" value={f.status} onChange={set('status')}>{Object.entries(BSTATUS).map(([k, v]) => <option key={k} value={k}>{v}</option>)}</select>
          </Field>
          <Field label="Tags" help="Comma separated"><input className="input" placeholder="distributor, UAE, school" value={f.tags} onChange={set('tags')} /></Field>
        </div>
        <Field label="Notes (internal)"><textarea className="input" rows={3} value={f.notes} onChange={set('notes')} /></Field>
        <Field label={isNew ? 'Website password (optional)' : 'Set a new website password'} error={errors.password}
          help="Give the buyer a login for prices and order tracking. Leave empty to keep as is.">
          <input className="input" type="password" autoComplete="new-password" value={f.password} onChange={set('password')} />
        </Field>
      </form>
    </Modal>
  );
}
