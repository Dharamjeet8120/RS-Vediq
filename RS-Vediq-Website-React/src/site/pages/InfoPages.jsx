/** Wholesale India, Export, OEM and About pages — all texts come from the admin panel. */
import { useSite } from '../SiteContext';
import { Link } from '../../lib/router';
import { StackTable } from '../components/Common';

const Ticks = ({ items }) => (
  <ul className="tick">
    {items.map((i, n) => <li key={n}>{i.title}</li>)}
  </ul>
);

export function Wholesale() {
  const { s, sec, media } = useSite();
  const who = sec('WHOLESALE_WHO'), get = sec('WHOLESALE_GET'), terms = sec('WHOLESALE_TERMS');
  return (
    <>
      <div className="band dk">
        <div className="wrap hero">
          <div>
            <h1>{s('wholesale.title')}</h1>
            <p className="lead">{s('wholesale.lead')}</p>
            <div className="row"><Link className="btn" to="/contact">{s('wholesale.cta') || 'Ask for wholesale price list'}</Link></div>
          </div>
          <img className="wide-img" src={media(s('wholesale.image')) || '/img/plain-socks.jpg'} alt="Plain socks in white, black, navy, charcoal and beige" />
        </div>
      </div>
      {(who.length > 0 || get.length > 0) && (
        <div className="band peach">
          <div className="wrap g2">
            {who.length > 0 && <div><h2>{s('wholesale.who.title')}</h2><Ticks items={who} /></div>}
            {get.length > 0 && <div><h2>{s('wholesale.get.title')}</h2><Ticks items={get} /></div>}
          </div>
        </div>
      )}
      {terms.length > 0 && (
        <div className="band grey">
          <div className="wrap">
            <h2>{s('wholesale.terms.title')}</h2>
            <StackTable head={['Item', 'Details']} rows={terms.map(i => [i.title, i.body])} />
          </div>
        </div>
      )}
    </>
  );
}

export function Export() {
  const { s, sec } = useSite();
  const services = sec('EXPORT_SERVICES'), price = sec('EXPORT_PRICE_TERMS'), docs = sec('EXPORT_DOCS'), regs = sec('EXPORT_REGISTRATIONS'), markets = sec('EXPORT_MARKETS');
  return (
    <>
      <div className="band dk">
        <div className="wrap">
          <h1>{s('export.title')}</h1>
          <p className="lead">{s('export.lead')}</p>
          <div className="row"><Link className="btn" to="/contact?type=export">{s('export.cta') || 'Send an export inquiry'}</Link></div>
        </div>
      </div>
      <div className="band peach">
        <div className="wrap g2">
          {services.length > 0 && <div><h2>{s('export.services.title')}</h2><Ticks items={services} /></div>}
          {price.length > 0 && (
            <div>
              <h2>{s('export.price.title')}</h2>
              <StackTable stack={false} rows={price.map(i => [{ th: i.title }, i.body])} />
              {s('export.price.note') && <p className="note" style={{ marginTop: 10 }}>{s('export.price.note')}</p>}
            </div>
          )}
        </div>
      </div>
      <div className="band grey">
        <div className="wrap g2">
          {docs.length > 0 && <div><h2>{s('export.docs.title')}</h2><Ticks items={docs} /></div>}
          {regs.length > 0 && (
            <div>
              <h2>{s('export.regs.title')}</h2>
              <Ticks items={regs} />
              {s('export.regs.note') && <p className="note" style={{ marginTop: 10 }}>{s('export.regs.note')}</p>}
            </div>
          )}
        </div>
      </div>
      {markets.length > 0 && (
        <div className="band peach">
          <div className="wrap">
            <h2>{s('export.markets.title')}</h2>
            <div className="row" style={{ marginTop: 14 }}>
              {markets.map((i, n) => <span key={n} className="tag" style={{ fontSize: 15, padding: '8px 14px' }}>{i.title}</span>)}
            </div>
          </div>
        </div>
      )}
    </>
  );
}

export function Oem() {
  const { s, sec, media } = useSite();
  const custom = sec('OEM_CUSTOMISE'), steps = sec('OEM_STEPS');
  return (
    <>
      <div className="band sky">
        <div className="wrap hero">
          <div>
            <h1>{s('oem.title')}</h1>
            <p className="lead">{s('oem.lead')}</p>
            <div className="row"><Link className="btn" to="/contact?type=oem">{s('oem.cta') || 'Start a custom order'}</Link></div>
          </div>
          <img className="wide-img" src={media(s('oem.image')) || '/img/oem-socks.jpg'} alt="OEM branded socks collection with custom wrap bands" />
        </div>
      </div>
      {custom.length > 0 && (
        <div className="band grey">
          <div className="wrap">
            <h2>{s('oem.customise.title')}</h2>
            <div className="g3" style={{ marginTop: 22 }}>
              {custom.map((i, n) => <div key={n} className="card"><h3>{i.title}</h3>{i.body && <p>{i.body}</p>}</div>)}
            </div>
          </div>
        </div>
      )}
      {steps.length > 0 && (
        <div className="band peach">
          <div className="wrap">
            <h2>{s('oem.steps.title')}</h2>
            <ol className="steps" style={{ marginTop: 22 }}>
              {steps.map((i, n) => <li key={n}><h3>{i.title}</h3>{i.body && <p>{i.body}</p>}</li>)}
            </ol>
          </div>
        </div>
      )}
    </>
  );
}

export function About() {
  const { s, settings, sec } = useSite();
  const values = sec('ABOUT_VALUES');
  const paras = String(settings['about.body'] || '').split(/\n\s*\n/).map(x => x.trim()).filter(Boolean);
  return (
    <>
      <div className="band sky">
        <div className="wrap g2">
          <div>
            <h1>{s('about.title')}</h1>
            <p className="lead">{s('about.lead')}</p>
            {paras.map((p, i) => <p key={i}>{p}</p>)}
          </div>
          {values.length > 0 && (
            <div className="card" style={{ alignSelf: 'start' }}>
              <h3>{s('about.values.title')}</h3>
              <ul className="tick">
                {values.map((i, n) => <li key={n}><b>{i.title}</b>{i.body ? ' — ' + i.body : ''}</li>)}
              </ul>
            </div>
          )}
        </div>
      </div>
      {s('about.beyond.title') && (
        <div className="band dk">
          <div className="wrap">
            <h2>{s('about.beyond.title')}</h2>
            <p>{s('about.beyond.body')}</p>
          </div>
        </div>
      )}
    </>
  );
}
