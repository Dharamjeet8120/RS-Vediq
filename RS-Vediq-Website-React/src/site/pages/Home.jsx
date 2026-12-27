import { useSite } from '../SiteContext';
import { Link } from '../../lib/router';
import { lines } from '../../lib/util';
import { Icon } from '../icons';
import { Reveal, SmartLink } from '../components/Common';

const HERO = ['/img/s01.jpg', '/img/s24.jpg', '/img/s45.jpg', '/img/s59.jpg'];
const HERO_ALT = ['Striped crew socks in five colours', 'Argyle ankle socks', "Printed women's ankle socks", 'No-show loafer socks'];

export default function Home({ openProduct }) {
  const { s, settings, sec, products, t, media } = useSite();
  const hero = lines(settings['home.hero_images']);
  const heroImgs = HERO.map((u, i) => hero[i] || u);
  const catalogue = s('catalogue.file');
  const stats = sec('HOME_STATS'), buy = sec('HOME_BUY_WAYS'), who = sec('HOME_WHO'), why = sec('HOME_WHY');
  const quotes = sec('HOME_TESTIMONIALS'), steps = sec('HOME_STEPS');

  return (
    <>
      <div className="band sky hero-band">
        <div className="wrap hero">
          <div>
            {s('home.kicker') && <p className="kicker">{s('home.kicker')}</p>}
            <h1>{s('home.title')}</h1>
            {s('home.lead') && <p className="lead">{s('home.lead')}</p>}
            <div className="row">
              <Link className="btn" to="/contact">{t('Request a quote')}</Link>
              <Link className="btn ghost" to="/products">{t('Explore products')}</Link>
              {catalogue && (
                <a className="btn ghost" href={media(catalogue)} target="_blank" rel="noopener">
                  {s('catalogue.label') || 'Download catalogue'}
                </a>
              )}
            </div>
            <ul className="facts">
              {lines(settings['home.facts']).map(x => <li key={x}>{x}</li>)}
            </ul>
          </div>
          <div className="collage" aria-label="Sample sock designs">
            {heroImgs.map((u, i) => <img key={i} src={media(u)} alt={HERO_ALT[i]} />)}
          </div>
        </div>
      </div>

      {stats.length > 0 && (
        <div className="stats">
          <div className="wrap">
            {stats.map((i, n) => (
              <div key={n}><b>{i.title}</b><span>{i.body}</span></div>
            ))}
          </div>
        </div>
      )}

      {buy.length > 0 && (
        <div className="band">
          <div className="wrap">
            <Reveal><h2>{s('home.buy.title')}</h2><p className="lead">{s('home.buy.lead')}</p></Reveal>
            <div className="split">
              {buy.map((i, n) => (
                <div key={n} className={'card big ' + (n % 2 ? 'peach-card' : 'blue-card')}>
                  <Icon name={i.icon} />
                  <h3>{i.title}</h3>
                  {i.body && <p>{i.body}</p>}
                  {i.linkLabel && <SmartLink className="more" href={i.linkUrl}>{i.linkLabel}</SmartLink>}
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      <div className="band peach">
        <div className="wrap">
          <Reveal><h2>{s('home.range.title')}</h2><p className="lead">{s('home.range.lead')}</p></Reveal>
          <div className="g3">
            {products.filter(p => p.home).slice(0, 6).map(p => (
              <Link key={p.slug} className="card" to={'/products/' + p.slug} style={{ textDecoration: 'none' }} onClick={e => { e.preventDefault(); openProduct(p.slug); }}>
                {p.img && <img className={'ph' + (p.wide ? ' fit' : '')} src={media(p.img)} alt={p.name} loading="lazy" />}
                <h3>{p.name}</h3>
                <p style={{ color: 'var(--mute)' }}>{p.desc}</p>
              </Link>
            ))}
          </div>
          <p style={{ marginTop: 22 }}><Link className="btn" to="/products">{t('See all products & designs')}</Link></p>
        </div>
      </div>

      {who.length > 0 && (
        <div className="band">
          <div className="wrap">
            <Reveal><h2>{s('home.who.title')}</h2><p className="lead">{s('home.who.lead')}</p></Reveal>
            <div className="who">
              {who.map((i, n) => <div key={n}><Icon name={i.icon} /><b>{i.title}</b></div>)}
            </div>
          </div>
        </div>
      )}

      {why.length > 0 && (
        <div className="band dk">
          <div className="wrap">
            <Reveal><h2>{s('home.why.title')}</h2></Reveal>
            <div className="g3 g4">
              {why.map((i, n) => (
                <div key={n} className="card"><Icon name={i.icon} /><h3>{i.title}</h3>{i.body && <p>{i.body}</p>}</div>
              ))}
            </div>
          </div>
        </div>
      )}

      {quotes.length > 0 && (
        <div className="band peach">
          <div className="wrap">
            <Reveal><h2>{s('home.testimonials.title')}</h2></Reveal>
            <div className="quotes">
              {quotes.map((i, n) => (
                <figure key={n} className="quote" style={{ margin: 0 }}><p>{i.body}</p><b>— {i.title}</b></figure>
              ))}
            </div>
          </div>
        </div>
      )}

      {steps.length > 0 && (
        <div className="band grey">
          <div className="wrap">
            <Reveal><h2>{s('home.steps.title')}</h2></Reveal>
            <ol className="steps">
              {steps.map((i, n) => <li key={n}><h3>{i.title}</h3>{i.body && <p>{i.body}</p>}</li>)}
            </ol>
          </div>
        </div>
      )}
    </>
  );
}
