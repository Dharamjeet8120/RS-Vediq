import { useEffect, useState } from 'react';
import { useAdmin, AdminLink, PageHeader, Loading, Badge, STATUS, fmtDay, ago, kb } from '../ui';
import { Ic } from '../icons';

const PAGE_NAMES = { home: 'Home', products: 'Products', wholesale: 'Wholesale India', export: 'Export', oem: 'OEM', about: 'About', contact: 'Contact / quote', blog: 'News', account: 'Buyer account' };

function Bars({ days, label, unit = '' }) {
  const W = 600, H = 170, bw = W / Math.max(1, days.length);
  const max = Math.max(1, ...days.map(x => x.count));
  return (
    <svg className="chart" viewBox={`0 0 ${W} ${H}`} preserveAspectRatio="none" role="img" aria-label={label}>
      {days.map((x, i) => {
        const h = Math.round((x.count / max) * (H - 30));
        return (
          <g key={x.date}>
            <rect className={'bar' + (unit ? ' v' : '')} x={i * bw + 2} y={H - 18 - h} width={bw - 4} height={Math.max(h, x.count ? 2 : 0)} rx="2">
              <title>{fmtDay(x.date)}: {x.count}{unit}</title>
            </rect>
            {i % 5 === 0 && <text x={i ? i * bw + bw / 2 : 2} y={H - 3} textAnchor={i ? 'middle' : 'start'}>{fmtDay(x.date)}</text>}
          </g>
        );
      })}
    </svg>
  );
}

function Top({ list, empty }) {
  if (!list.length) return <p className="muted small">{empty}</p>;
  return list.map(x => (
    <div className="hbar" key={x.label}>
      <span>{x.label}</span>
      <b style={{ textAlign: 'right' }}>{x.count}</b>
      <div className="tr"><i style={{ width: (x.count / list[0].count) * 100 + '%' }} /></div>
    </div>
  ));
}

const Stat = ({ to, icon, color, value, of, label }) => {
  const inner = (
    <>
      <div className={'ic ' + color}><Ic name={icon} /></div>
      <div><b>{value}{of != null && <span className="small faint"> / {of}</span>}</b><span>{label}</span></div>
    </>
  );
  return to ? <AdminLink className="card stat" to={to}>{inner}</AdminLink> : <div className="card stat">{inner}</div>;
};

export default function Dashboard() {
  const { me, refreshCounts, fail } = useAdmin();
  const [d, setD] = useState(null);
  useEffect(() => {
    refreshCounts().then(x => (x ? setD(x) : fail(new Error('Could not load the dashboard'))));
  }, []); // eslint-disable-line react-hooks/exhaustive-deps
  if (!d) return <Loading />;
  const s = d.enquiriesByStatus;
  const hour = new Date().getHours();
  const hello = hour < 12 ? 'Good morning' : hour < 17 ? 'Good afternoon' : 'Good evening';
  const today = new Date(new Date().toDateString());

  return (
    <>
      <PageHeader title={`${hello}, ${(me.name || '').split(' ')[0] || 'Admin'}`} sub="Here is what is happening on your website."
        actions={<><AdminLink className="btn" to="products"><Ic name="plus" /> Add product</AdminLink><AdminLink className="btn pri" to="enquiries?status=NEW"><Ic name="inbox" /> New enquiries</AdminLink></>} />
      <div className="stats">
        <Stat to="enquiries?status=NEW" icon="inbox" color="c-gold" value={s.NEW || 0} label="New enquiries waiting" />
        <Stat to="enquiries?followUp=1" icon="bell" color="c-blue" value={d.followUpsDue || 0} label="Follow-ups due today" />
        <Stat icon="eye" color="c-violet" value={d.views7Days || 0} label="Website visits · 7 days" />
        <Stat to="products" icon="sock" color="c-green" value={d.productsActive} of={d.productsTotal} label="Products live" />
        <Stat to="designs" icon="grid" color="c-violet" value={d.designsActive} of={d.designsTotal} label="Designs live" />
      </div>
      <div className="stats">
        <Stat to="buyers?status=PENDING" icon="users" color="c-gold" value={d.buyersPending || 0} of={d.buyersTotal || 0} label="Buyers waiting approval" />
        <Stat to="enquiries?kind=SAMPLE" icon="sample" color="c-blue" value={d.samplesRequested || 0} label="Sample requests" />
        <Stat to="quotations" icon="quote" color="c-violet" value={d.quotationsSent || 0} label={`Quotations sent · ${d.quotationsAccepted || 0} accepted`} />
        <Stat to="orders" icon="box" color="c-green" value={d.ordersActive || 0} label="Orders in progress" />
      </div>
      <div className="dash">
        <div style={{ display: 'grid', gap: 16, alignContent: 'start' }}>
          <div className="card">
            <div className="hd"><h2>Enquiries · last 30 days</h2><span className="muted small">{d.daily.reduce((a, x) => a + x.count, 0)} total</span></div>
            <div className="bd"><Bars days={d.daily} label="Enquiries per day" /></div>
          </div>
          <div className="card">
            <div className="hd"><h2>Website visits · last 30 days</h2><span className="muted small">{d.views30Days || 0} visits · {d.conversionRate || 0}% sent an enquiry</span></div>
            <div className="bd">
              <Bars days={d.viewsDaily || []} label="Website visits per day" unit=" visits" />
              <p className="small faint" style={{ margin: '6px 0 0' }}>Counted without cookies; search-engine bots are ignored.</p>
            </div>
          </div>
          <div className="card">
            <div className="hd"><h2>Latest enquiries</h2><AdminLink className="btn sm" to="enquiries">View all</AdminLink></div>
            <div className="bd" style={{ paddingTop: 4, paddingBottom: 4 }}>
              {d.latest.length ? d.latest.map(e => (
                <AdminLink key={e.id} className="list-row" to={'enquiries?open=' + e.id}>
                  <div className="avatar" style={{ background: 'var(--gold)' }}>{(e.name || '?')[0].toUpperCase()}</div>
                  <div className="tx"><b>{e.name}</b>{e.company && <span className="muted"> · {e.company}</span>}<div className="small muted">{e.inquiryType || 'Enquiry'} · {ago(e.createdAt)}</div></div>
                  <Badge s={e.status} />
                </AdminLink>
              )) : <div className="empty">No enquiries yet. They will appear here when buyers use the quote form.</div>}
            </div>
          </div>
        </div>
        <div style={{ display: 'grid', gap: 16, alignContent: 'start' }}>
          {(d.followUps || []).length > 0 && (
            <div className="card">
              <div className="hd"><h2><Ic name="bell" /> Follow up today</h2><AdminLink className="btn sm" to="enquiries?followUp=1">All</AdminLink></div>
              <div className="bd" style={{ paddingTop: 4, paddingBottom: 4 }}>
                {d.followUps.map(e => {
                  const late = new Date(e.followUpDate) < today;
                  return (
                    <AdminLink key={e.id} className="list-row" to={'enquiries?followUp=1&open=' + e.id}>
                      <div className="tx"><b>{e.name}</b>{e.company && <span className="muted"> · {e.company}</span>}
                        <div className={'small' + (late ? '' : ' muted')} style={late ? { color: 'var(--red)' } : undefined}>Due {fmtDay(e.followUpDate)}</div></div>
                      <Badge s={e.status} />
                    </AdminLink>
                  );
                })}
              </div>
            </div>
          )}
          <div className="card">
            <div className="hd"><h2>Enquiry pipeline</h2></div>
            <div className="bd">
              {Object.keys(STATUS).map(k => (
                <AdminLink key={k} className="list-row" to={'enquiries?status=' + k}><div className="tx"><Badge s={k} /></div><b>{s[k] || 0}</b></AdminLink>
              ))}
            </div>
          </div>
          <div className="card"><div className="hd"><h2>Most requested · 30 days</h2></div><div className="bd"><Top list={d.topProducts} empty="No data yet." /></div></div>
          <div className="card"><div className="hd"><h2>Enquiry types</h2></div><div className="bd"><Top list={d.byType} empty="No data yet." /></div></div>
          <div className="card"><div className="hd"><h2>Most visited pages · 30 days</h2></div>
            <div className="bd"><Top list={(d.topPages || []).map(x => ({ label: PAGE_NAMES[x.label] || x.label, count: x.count }))} empty="No visits counted yet." /></div></div>
          <div className="card"><div className="bd small muted">Image library: <b>{d.mediaCount}</b> images · {kb(d.mediaBytes)}</div></div>
        </div>
      </div>
    </>
  );
}
