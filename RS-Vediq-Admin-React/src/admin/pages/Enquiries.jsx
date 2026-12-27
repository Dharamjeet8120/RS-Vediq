import { useCallback, useEffect, useState } from 'react';
import { useAdmin, AdminLink, PageHeader, Tabs, Search, Pager, Empty, Drawer, Field, Btn, Badge, STATUS, fmtDay, fmtDate, ago, todayIso, parseItems, downloadResponse, useDebounced } from '../ui';
import { Ic } from '../icons';
import { mediaUrl } from '../../lib/api';
import { BuyerCard } from './Sales';

export default function Enquiries({ query }) {
  const { api, toast, fail, confirm, refreshCounts } = useAdmin();
  const [filter, setFilter] = useState(() => (query.get('followUp') === '1' ? 'FOLLOWUP' : query.get('kind') === 'SAMPLE' ? 'SAMPLE' : query.get('status') || ''));
  const [q, setQ] = useState('');
  const dq = useDebounced(q);
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null);
  const [counts, setCounts] = useState(null);
  const [sel, setSel] = useState(new Set());
  const [openId, setOpenId] = useState(() => Number(query.get('open')) || null);
  const [buyerId, setBuyerId] = useState(null);

  const load = useCallback(async () => {
    const followUp = filter === 'FOLLOWUP', kind = filter === 'SAMPLE' ? 'SAMPLE' : '';
    const status = followUp || kind ? '' : filter;
    try {
      setData(await api('GET', `/api/admin/enquiries?page=${page}&size=20&status=${status}&q=${encodeURIComponent(dq)}&followUp=${followUp}&kind=${kind}`));
    } catch (e) { fail(e); }
  }, [api, fail, filter, page, dq]);
  const loadCounts = useCallback(() => api('GET', '/api/admin/dashboard').then(setCounts, () => {}), [api]);
  const reload = () => { load(); loadCounts(); refreshCounts(); };

  useEffect(() => { load(); }, [load]);
  useEffect(() => { loadCounts(); }, [loadCounts]);
  useEffect(() => { setPage(0); setSel(new Set()); }, [filter, dq]);

  const tabItems = [
    ['', 'All', counts?.enquiriesTotal],
    ...Object.entries(STATUS).map(([k, v]) => [k, v, counts?.enquiriesByStatus[k] || 0]),
    ['FOLLOWUP', <><Ic name="bell" /> Follow-up due</>, counts?.followUpsDue || 0],
    ['SAMPLE', <><Ic name="sample" /> Sample requests</>, counts?.samplesRequested || 0]
  ];

  const toggle = id => setSel(s => { const n = new Set(s); n.has(id) ? n.delete(id) : n.add(id); return n; });
  const bulkStatus = async status => {
    if (!status) return;
    try { await api('PUT', '/api/admin/enquiries/status', { ids: [...sel], status }); toast('Status updated'); setSel(new Set()); reload(); } catch (e) { fail(e); }
  };
  const bulkDelete = async () => {
    if (!(await confirm(`Delete ${sel.size} enquiry(ies) permanently? This cannot be undone.`, { danger: true, ok: 'Delete' }))) return;
    try { await api('POST', '/api/admin/enquiries/delete', { ids: [...sel] }); toast('Deleted'); setSel(new Set()); reload(); } catch (e) { fail(e); }
  };
  const exportCsv = async () => {
    try {
      const res = await api('GET', `/api/admin/enquiries/export?status=${['FOLLOWUP', 'SAMPLE'].includes(filter) ? '' : filter}&q=${encodeURIComponent(dq)}`, undefined, { raw: true });
      await downloadResponse(res, `enquiries-${todayIso()}.csv`);
    } catch (e) { fail(e); }
  };

  const rows = data?.content || [];
  const allSel = rows.length > 0 && rows.every(e => sel.has(e.id));
  return (
    <>
      <PageHeader title="Enquiries" sub="Quote requests sent from the website contact form." actions={<Btn onClick={exportCsv}><Ic name="download" /> Export to Excel (CSV)</Btn>} />
      <Tabs items={tabItems} value={filter} onChange={setFilter} />
      <div className="toolbar"><Search value={q} onChange={setQ} placeholder="Search name, company, email, phone, product…" /></div>
      {sel.size > 0 && (
        <div className="bulkbar">
          <b>{sel.size} selected</b><span style={{ flex: 1 }} />
          <select aria-label="Change status" value="" onChange={e => bulkStatus(e.target.value)}>
            <option value="">Mark as…</option>
            {Object.entries(STATUS).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
          </select>
          <button className="btn sm" onClick={bulkDelete}><Ic name="trash" /> Delete</button>
          <button className="btn sm" onClick={() => setSel(new Set())}>Clear</button>
        </div>
      )}
      <div className="card">
        <div className="tbl-wrap">
          {!data ? null : !rows.length ? (
            <Empty>{dq || filter ? 'No enquiries match this filter.' : 'No enquiries yet. They will appear here when buyers use the quote form.'}</Empty>
          ) : (
            <table className="tbl">
              <thead><tr>
                <th className="w1"><input type="checkbox" aria-label="Select all" checked={allSel} onChange={e => setSel(s => { const n = new Set(s); rows.forEach(x => (e.target.checked ? n.add(x.id) : n.delete(x.id))); return n; })} /></th>
                <th>Received</th><th>Buyer</th><th>Contact</th><th>Type</th><th>Product · Qty</th><th>Status</th>
              </tr></thead>
              <tbody>
                {rows.map(e => {
                  const items = parseItems(e.items);
                  return (
                    <tr key={e.id} className={'click' + (sel.has(e.id) ? ' sel' : '')} onClick={ev => (ev.target.closest('td:first-child') ? toggle(e.id) : setOpenId(e.id))}>
                      <td><input type="checkbox" aria-label="Select" checked={sel.has(e.id)} onChange={() => {}} /></td>
                      <td className="nowrap"><b style={{ fontWeight: e.status === 'NEW' ? 700 : 500 }}>{fmtDay(e.createdAt)}</b><div className="small faint">{ago(e.createdAt)}</div></td>
                      <td><b>{e.name}</b>{e.company && <div className="small muted">{e.company}</div>}{e.location && <div className="small faint">{e.location}</div>}</td>
                      <td className="small">{e.email}{e.email && <br />}{e.phone}</td>
                      <td className="small">{e.kind === 'SAMPLE' && <><span className="badge k-sample">Sample</span>{' '}</>}{e.inquiryType || '—'}{items.length > 0 && <div className="faint">{items.length} designs in list</div>}</td>
                      <td className="small">{e.product || '—'}{e.quantity && <div className="faint">{e.quantity} pairs</div>}</td>
                      <td><Badge s={e.status} />{e.followUpDate && <div className="small" style={{ marginTop: 4, color: new Date(e.followUpDate) <= new Date() ? 'var(--red)' : 'var(--mute)' }}><Ic name="bell" className="mini" /> {fmtDay(e.followUpDate)}</div>}</td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          )}
        </div>
        <Pager data={data} onPage={setPage} showRange />
      </div>
      {openId && <EnquiryDrawer id={openId} onClose={() => setOpenId(null)} onChanged={reload} onBuyer={id => { setOpenId(null); setBuyerId(id); }} />}
      {buyerId && <BuyerCard id={buyerId} onClose={() => setBuyerId(null)} />}
    </>
  );
}

function EnquiryDrawer({ id, onClose, onChanged, onBuyer }) {
  const { api, toast, fail, confirm } = useAdmin();
  const [e, setE] = useState(null);
  const [form, setForm] = useState(null);
  useEffect(() => {
    api('GET', '/api/admin/enquiries/' + id).then(x => {
      setE(x);
      setForm({ status: x.status, followUpDate: x.followUpDate || '', adminNotes: x.adminNotes || '' });
    }, err => { fail(err); onClose(); });
  }, [id]); // eslint-disable-line react-hooks/exhaustive-deps
  if (!e) return null;
  const items = parseItems(e.items);
  const phone = (e.phone || '').replace(/\D/g, '');
  const wa = phone ? (phone.length === 10 ? '91' + phone : phone) : '';
  const subject = encodeURIComponent('Re: your socks enquiry – RS Vediq International');
  const save = async ev => {
    ev?.preventDefault();
    try {
      await api('PATCH', '/api/admin/enquiries/' + id, form);
      toast('Enquiry updated');
      onClose();
      onChanged();
    } catch (err) { fail(err); }
  };
  const del = async () => {
    if (!(await confirm('Delete this enquiry permanently?', { danger: true, ok: 'Delete' }))) return;
    try { await api('POST', '/api/admin/enquiries/delete', { ids: [id] }); toast('Deleted'); onClose(); onChanged(); } catch (err) { fail(err); }
  };
  return (
    <Drawer title={e.name} onClose={onClose} footer={<>
      {e.email && <a className="btn" href={`mailto:${e.email}?subject=${subject}`}><Ic name="mail" /> Reply by email</a>}
      {wa && <a className="btn" target="_blank" rel="noopener" href={'https://wa.me/' + wa}><Ic name="wa" /> WhatsApp</a>}
      {e.phone && <a className="btn" href={'tel:' + e.phone}><Ic name="phone" /> Call</a>}
      <span style={{ flex: 1 }} />
      <button className="btn danger" onClick={del} aria-label="Delete"><Ic name="trash" /></button>
    </>}>
      <div style={{ marginBottom: 14 }}><Badge s={e.status} /> <span className="muted small">· received {fmtDate(e.createdAt)}</span></div>
      <dl className="kv">
        <dt>Company</dt><dd>{e.company || '—'}</dd>
        <dt>Email</dt><dd>{e.email ? <a href={'mailto:' + e.email}>{e.email}</a> : '—'}</dd>
        <dt>Phone</dt><dd>{e.phone ? <a href={'tel:' + e.phone}>{e.phone}</a> : '—'}</dd>
        <dt>Location</dt><dd>{e.location || '—'}</dd>
        <dt>Type</dt><dd>{e.inquiryType || '—'}</dd>
        <dt>Product</dt><dd>{e.product || '—'}</dd>
        <dt>Quantity</dt><dd>{e.quantity || '—'}</dd>
      </dl>
      {e.kind === 'SAMPLE' && <div className="alert info">The buyer asked for <b>samples</b> of these designs.</div>}
      {items.length > 0 && (
        <>
          <div className="lbl" style={{ marginBottom: 6 }}>Designs / products in the buyer's list</div>
          <div className="tbl-wrap" style={{ marginBottom: 14 }}>
            <table className="tbl"><thead><tr><th>Item</th><th className="r">Qty (pairs)</th></tr></thead>
              <tbody>{items.map((i, n) => (
                <tr key={n}><td>{i.image && <img className="thumb" src={mediaUrl(i.image)} alt="" style={{ verticalAlign: 'middle', marginRight: 8 }} />}<b>{i.code || ''}</b> {i.name || ''}</td><td className="r">{i.qty ?? '—'}</td></tr>
              ))}</tbody>
            </table>
          </div>
        </>
      )}
      <div className="lbl" style={{ marginBottom: 6 }}>Message</div>
      <div className="msgbox">{e.message || '(no message)'}</div>
      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginBottom: 16 }}>
        <AdminLink className="btn gold" to={'quotations?enquiry=' + e.id}><Ic name="quote" /> Create quotation</AdminLink>
        {e.buyerId && <button className="btn" onClick={() => onBuyer(e.buyerId)}><Ic name="users" /> Buyer profile</button>}
      </div>
      <form onSubmit={save}>
        <Field label="Status">
          <select className="input" autoFocus={e.status === 'NEW'} value={form.status} onChange={x => setForm({ ...form, status: x.target.value })}>
            {Object.entries(STATUS).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
          </select>
        </Field>
        <Field label="Follow-up date" help="The enquiry shows on the dashboard on this date.">
          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
            <input className="input" type="date" value={form.followUpDate} onChange={x => setForm({ ...form, followUpDate: x.target.value })} style={{ maxWidth: 190 }} />
            {[[1, '+1 day'], [3, '+3 days'], [7, '+1 week']].map(([n, l]) => (
              <button key={n} type="button" className="btn sm" onClick={() => setForm({ ...form, followUpDate: todayIso(n) })}>{l}</button>
            ))}
            <button type="button" className="btn sm ghost" onClick={() => setForm({ ...form, followUpDate: '' })}>Clear</button>
          </div>
        </Field>
        <Field label="Internal notes">
          <textarea className="input" rows={4} placeholder="Price quoted, sample sent, next step… (only admins see this)" value={form.adminNotes} onChange={x => setForm({ ...form, adminNotes: x.target.value })} />
        </Field>
        <Btn type="submit" className="pri" onClick={save}>Save changes</Btn>
      </form>
      <p className="small faint" style={{ marginTop: 18 }}>IP {e.sourceIp || '—'}</p>
    </Drawer>
  );
}
