import { useEffect, useState } from 'react';
import { useSite } from '../SiteContext';
import { Link } from '../../lib/router';
import { request } from '../../lib/api';
import { markdownToHtml } from '../../lib/util';

const useDate = () => {
  const { isHi } = useSite();
  return d => {
    const x = new Date(d);
    return isNaN(x) ? '' : x.toLocaleDateString(isHi ? 'hi-IN' : 'en-IN', { day: 'numeric', month: 'long', year: 'numeric' });
  };
};

export function BlogList() {
  const { posts, live, t, media } = useSite();
  const fmt = useDate();
  return (
    <div className="band sky">
      <div className="wrap">
        <h1>{t('News & updates')}</h1>
        <p className="lead">{t('New collections, trade fairs and export updates from our factory.')}</p>
        <div className="g3 posts">
          {posts.length ? (
            posts.map(p => (
              <Link key={p.slug} className="card" to={'/blog/' + p.slug}>
                {p.coverImage && <img src={media(p.coverImage)} alt="" loading="lazy" />}
                <div>
                  <time>{fmt(p.publishedAt)}</time>
                  <h3 style={{ marginTop: 6 }}>{p.title}</h3>
                  {p.excerpt && <p>{p.excerpt}</p>}
                  <span style={{ color: 'var(--denim)', fontWeight: 600 }}>{t('Read more →')}</span>
                </div>
              </Link>
            ))
          ) : (
            <p className="note">{live ? 'No news yet.' : 'Loading…'}</p>
          )}
        </div>
      </div>
    </div>
  );
}

export function BlogPost({ slug }) {
  const { t, media, s, toast } = useSite();
  const fmt = useDate();
  const [post, setPost] = useState(null);
  const [missing, setMissing] = useState(false);
  useEffect(() => {
    setPost(null);
    setMissing(false);
    request('GET', '/api/public/posts/' + encodeURIComponent(slug))
      .then(p => {
        setPost(p);
        document.title = p.title + ' – ' + (s('company.name') || 'RS Vediq International');
      })
      .catch(() => setMissing(true));
  }, [slug]); // eslint-disable-line react-hooks/exhaustive-deps

  const share = async () => {
    const u = window.location.origin + '/blog/' + slug;
    try {
      if (navigator.share) await navigator.share({ title: post.title, url: u });
      else {
        await navigator.clipboard.writeText(u);
        toast(t('Link copied'));
      }
    } catch {
      /* closed the share sheet */
    }
  };

  return (
    <div className="band sky">
      <div className="wrap">
        <article className="post">
          <p><Link to="/blog">{t('← All news')}</Link></p>
          {missing ? (
            <p>This article could not be found.</p>
          ) : !post ? (
            <p className="note">Loading…</p>
          ) : (
            <>
              <time>{fmt(post.publishedAt)}</time>
              <h1 style={{ marginTop: 8 }}>{post.title}</h1>
              {post.coverImage && <img className="cover" src={media(post.coverImage)} alt="" />}
              {/* markdownToHtml escapes all text first, so this is safe */}
              <div dangerouslySetInnerHTML={{ __html: markdownToHtml(post.body, media) }} />
              <div className="row" style={{ marginTop: 28 }}>
                <Link className="btn" to="/contact">Get a quote</Link>
                <button type="button" className="btn ghost" onClick={share}>Share</button>
              </div>
            </>
          )}
        </article>
      </div>
    </div>
  );
}
