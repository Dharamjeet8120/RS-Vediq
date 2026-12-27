import { useEffect, useState } from 'react';
import { useSite } from '../SiteContext';
import { Link } from '../../lib/router';
import { backendUrl } from '../../lib/api';
import { AuthForm } from '../components/Dialogs';
import { money } from '../components/Common';

const QST = { SENT: ['Waiting for your reply', 'wait'], ACCEPTED: ['Accepted', 'ok'], REJECTED: ['Declined', ''], EXPIRED: ['Expired', ''] };

function Table({ head, rows, empty }) {
  if (!rows.length) return <p className="note">{empty}</p>;
  return (
    <table>
      <thead><tr>{head.map(h => <th key={h}>{h}</th>)}</tr></thead>
      <tbody>{rows}</tbody>
    </table>
  );
}

export default function Account() {
  const { buyer, saveBuyer, logout, buyerApi, t, toast } = useSite();
  const [docs, setDocs] = useState(null);
  const [me, setMe] = useState(null);
  const [error, setError] = useState('');
  const [form, setForm] = useState(null);
  const [formErr, setFormErr] = useState('');

  useEffect(() => {
    if (!buyer) return;
    setError('');
    Promise.all([buyerApi('GET', '/api/buyer/me'), buyerApi('GET', '/api/buyer/documents')])
      .then(([m, d]) => {
        setMe(m);
        setDocs(d);
        setForm({ name: m.name || '', company: m.company || '', phone: m.phone || '', location: m.location || '', gstNumber: m.gstNumber || '', address: m.address || '' });
        saveBuyer({ ...buyer, buyer: m });
      })
      .catch(x => setError(x.message));
  }, [buyer?.token]); // eslint-disable-line react-hooks/exhaustive-deps

  if (!buyer)
    return (
      <div className="band sky">
        <div className="wrap">
          <div className="card" style={{ maxWidth: 480, margin: '0 auto' }}>
            <AuthForm inPage />
          </div>
        </div>
      </div>
    );

  const b = me || buyer.buyer || {};
  const save = async e => {
    e.preventDefault();
    setFormErr('');
    try {
      const m = await buyerApi('PUT', '/api/buyer/me', form);
      setMe(m);
      saveBuyer({ ...buyer, buyer: m });
      toast('Details saved');
    } catch (x) {
      setFormErr((x.fields && Object.values(x.fields)[0]) || x.message);
    }
  };
  const set = k => e => setForm({ ...form, [k]: e.target.value });

  return (
    <div className="band sky">
      <div className="wrap">
        <div className="row" style={{ justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
          <h1 style={{ margin: 0 }}>{t('My account')}</h1>
          <button type="button" className="btn ghost" onClick={() => logout()}>{t('Log out')}</button>
        </div>
        <p className="lead">{b.name}{b.company ? ' · ' + b.company : ''} · {b.email}</p>
        {error && <p className="form-err">{error}</p>}
        {!docs && !error && <p className="note">Loading…</p>}
        {docs && (
          <>
            {b.status !== 'APPROVED' ? (
              <div className="pend">
                <b>Your account is waiting for approval.</b>
                <br />
                We check every new buyer, usually within one working day. After approval the wholesale prices appear on the Products page.
              </div>
            ) : (
              <div className="pend" style={{ borderColor: '#1f8a4c', background: '#e4f5ea' }}>
                <b>✓ Approved buyer.</b> Wholesale prices are shown on the <Link to="/products">Products</Link> page.
              </div>
            )}
            <div className="docs">
              <div className="card">
                <h3>Quotations</h3>
                <Table head={['No.', 'Date', 'Total', '']} empty="No quotations yet. Send an enquiry and we will prepare one."
                  rows={docs.quotations.map(q => (
                    <tr key={q.number}>
                      <td><a href={backendUrl(q.link)} target="_blank" rel="noopener"><b>{q.number}</b></a></td>
                      <td>{q.date}</td>
                      <td>{money(q.total, q.currency === 'USD' ? 'USD' : 'INR')}</td>
                      <td><span className={'st ' + ((QST[q.status] || [])[1] || '')}>{(QST[q.status] || [q.status])[0]}</span></td>
                    </tr>
                  ))} />
              </div>
              <div className="card">
                <h3>Orders</h3>
                <Table head={['Order', 'Date', 'Status']} empty="No orders yet."
                  rows={docs.orders.map(o => (
                    <tr key={o.number}>
                      <td><a href={backendUrl(o.link)} target="_blank" rel="noopener"><b>{o.number}</b></a></td>
                      <td>{o.date === 'null' ? '' : o.date}</td>
                      <td><span className={'st ' + (o.status === 'DELIVERED' ? 'ok' : o.status === 'CANCELLED' ? '' : 'wait')}>{o.statusLabel}</span></td>
                    </tr>
                  ))} />
                <p className="note" style={{ marginTop: 10 }}>Click an order number to see its full tracking.</p>
              </div>
              <div className="card">
                <h3>Your enquiries</h3>
                <Table head={['Reference', 'Date', 'Type']} empty="No enquiries yet."
                  rows={docs.enquiries.map(e => (
                    <tr key={e.reference}><td>{e.reference}</td><td>{e.date}</td><td>{e.type}</td></tr>
                  ))} />
                <p style={{ marginTop: 12 }}><Link className="btn" to="/contact">New enquiry</Link></p>
              </div>
              {form && (
                <div className="card">
                  <h3>Company details</h3>
                  <form className="one" noValidate onSubmit={save}>
                    <label>{t('Your name *')}<input value={form.name} onChange={set('name')} maxLength={120} required /></label>
                    <label>{t('Company')}<input value={form.company} onChange={set('company')} maxLength={150} /></label>
                    <label>{t('Phone / WhatsApp')}<input value={form.phone} onChange={set('phone')} maxLength={30} /></label>
                    <label>{t('Country / City')}<input value={form.location} onChange={set('location')} maxLength={150} /></label>
                    <label>GST number<input value={form.gstNumber} onChange={set('gstNumber')} maxLength={30} /></label>
                    <label>Delivery address<textarea value={form.address} onChange={set('address')} maxLength={500} style={{ minHeight: 80 }} /></label>
                    <p className="form-err" role="alert">{formErr}</p>
                    <button className="btn" type="submit">Save</button>
                  </form>
                </div>
              )}
            </div>
          </>
        )}
      </div>
    </div>
  );
}
