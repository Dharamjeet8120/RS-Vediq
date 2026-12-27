import { useCallback, useEffect, useRef, useState } from 'react';
import { useAdmin, PageHeader, Empty, Modal, Field, Btn, Switch, ImageField, Loading, fmtDay, useFormErrors } from '../ui';
import { Ic } from '../icons';
import { mediaUrl, siteUrl } from '../../lib/api';
import { markdownToHtml } from '../../lib/util';

export default function Blog() {
  const { api, fail } = useAdmin();
  const [posts, setPosts] = useState(null);
  const [editing, setEditing] = useState(undefined);
  const load = useCallback(() => api('GET', '/api/admin/posts').then(setPosts, fail), [api, fail]);
  useEffect(() => { load(); }, [load]);
  return (
    <>
      <PageHeader title="News & articles" sub="Posts on the website’s News page — new collections, trade fairs, export updates. Good for Google ranking."
        actions={<button className="btn pri" onClick={() => setEditing(null)}><Ic name="plus" /> New article</button>} />
      <div className="card"><div className="tbl-wrap">
        {!posts ? <Loading /> : posts.length ? (
          <table className="tbl">
            <thead><tr><th className="w1" /><th>Article</th><th>Status</th><th>Date</th></tr></thead>
            <tbody>
              {posts.map(p => (
                <tr key={p.id} className="click" onClick={() => setEditing(p)}>
                  <td>{p.coverImage ? <img className="thumb" src={mediaUrl(p.coverImage)} alt="" /> : <div className="thumb" />}</td>
                  <td><b>{p.title}</b><div className="small muted">{(p.excerpt || '').slice(0, 120)}</div></td>
                  <td>{p.published ? <span className="badge b-on">Published</span> : <span className="badge b-off">Draft</span>}</td>
                  <td className="small">{fmtDay(p.publishedAt || p.createdAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        ) : <Empty icon="text">No articles yet.</Empty>}
      </div></div>
      {editing !== undefined && <PostEditor post={editing} onClose={() => setEditing(undefined)} onSaved={load} />}
    </>
  );
}

function PostEditor({ post, onClose, onSaved }) {
  const { api, toast, fail, confirm, pickMedia } = useAdmin();
  const isNew = !post;
  const p = post || { title: '', body: '', published: false };
  const [f, setF] = useState({ title: p.title || '', slug: p.slug || '', excerpt: p.excerpt || '', body: p.body || '', coverImage: p.coverImage || '', published: !!p.published });
  const [errors, showErrors, setErrors] = useFormErrors();
  const area = useRef(null);
  const set = k => e => setF({ ...f, [k]: e.target.value });

  /** Put markdown around the selected text in the editor. */
  const insert = (before, after = '') => {
    const t = area.current;
    const s = t.selectionStart, e = t.selectionEnd;
    const body = f.body.slice(0, s) + before + f.body.slice(s, e) + after + f.body.slice(e);
    setF(x => ({ ...x, body }));
    setTimeout(() => { t.focus(); t.selectionStart = t.selectionEnd = e + before.length + after.length; }, 0);
  };
  const addPhoto = async () => { const u = await pickMedia(); if (u) insert(`\n![photo](${u})\n`); };

  const save = async () => {
    if (!f.title.trim()) return setErrors({ title: 'Title is required' });
    const body = { ...f, title: f.title.trim(), slug: f.slug.trim() || null, coverImage: f.coverImage || null };
    try {
      await api(isNew ? 'POST' : 'PUT', isNew ? '/api/admin/posts' : '/api/admin/posts/' + p.id, body);
      toast(body.published ? 'Article published' : 'Draft saved');
      onClose();
      onSaved();
    } catch (e) { showErrors(e); }
  };
  const del = async () => {
    if (!(await confirm(`Delete “${p.title}”?`, { danger: true, ok: 'Delete' }))) return;
    try { await api('DELETE', '/api/admin/posts/' + p.id); toast('Deleted'); onClose(); onSaved(); } catch (e) { fail(e); }
  };

  return (
    <Modal title={isNew ? 'New article' : 'Edit article'} size="wide" onClose={onClose}
      footer={<>{!isNew && <button className="btn danger" onClick={del} aria-label="Delete"><Ic name="trash" /></button>}<span style={{ flex: 1 }} />
        <button className="btn" onClick={onClose}>Cancel</button><Btn className="pri" onClick={save}>Save</Btn></>}>
      <div className="grid2" style={{ alignItems: 'start' }}>
        <div>
          <Field label="Title *" error={errors.title}><input className="input" maxLength={200} value={f.title} onChange={set('title')} /></Field>
          <Field label="Short summary" help="Shown on the News list and in Google."><textarea className="input" rows={2} maxLength={500} value={f.excerpt} onChange={set('excerpt')} /></Field>
          <Field label="Article" help="## Heading · **bold** · - list item · [link text](https://…)">
            <div className="mdbar">
              <button type="button" className="btn sm" onClick={() => insert('\n## ')}>Heading</button>
              <button type="button" className="btn sm" onClick={() => insert('**', '**')}>Bold</button>
              <button type="button" className="btn sm" onClick={() => insert('\n- ')}>List</button>
              <button type="button" className="btn sm" onClick={addPhoto}><Ic name="image" /> Photo</button>
            </div>
            <textarea ref={area} className="input" rows={14} style={{ fontFamily: 'ui-monospace,monospace', fontSize: 14 }} value={f.body} onChange={set('body')} />
          </Field>
        </div>
        <div>
          <Field label="Cover photo"><ImageField value={f.coverImage} onChange={u => setF(x => ({ ...x, coverImage: u }))} /></Field>
          <Field label="URL name" error={errors.slug}><input className="input" placeholder="auto from title" value={f.slug} onChange={set('slug')} /></Field>
          <div className="field"><Switch checked={f.published} onChange={v => setF({ ...f, published: v })} label="Published on website" /></div>
          {p.published && p.slug && <p className="small"><a href={siteUrl('/blog/' + p.slug)} target="_blank" rel="noopener"><Ic name="ext" className="mini" /> View on website</a></p>}
          <div className="lbl">Preview</div>
          {/* markdownToHtml escapes the text first */}
          <div className="mdprev"><h3>{f.title}</h3><div dangerouslySetInnerHTML={{ __html: markdownToHtml(f.body, mediaUrl) }} /></div>
        </div>
      </div>
    </Modal>
  );
}
