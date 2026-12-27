import { useCallback, useEffect, useState } from 'react';
import { useAdmin, PageHeader, Search, Empty, Modal, Field, Btn, Pager, Loading, fmtDate, kb, isPdf, useDebounced } from '../ui';
import { Ic } from '../icons';
import { mediaUrl } from '../../lib/api';

export default function Media() {
  const { api, toast, fail } = useAdmin();
  const [q, setQ] = useState('');
  const dq = useDebounced(q);
  const [page, setPage] = useState(0);
  const [res, setRes] = useState(null);
  const [over, setOver] = useState(false);
  const [open, setOpen] = useState(null);

  const load = useCallback(() => api('GET', `/api/admin/media?page=${page}&size=60&q=${encodeURIComponent(dq)}`).then(setRes, fail), [api, fail, page, dq]);
  useEffect(() => { load(); }, [load]);
  useEffect(() => { setPage(0); }, [dq]);

  const upload = async files => {
    const list = [...files].filter(f => f.type.startsWith('image/') || f.type === 'application/pdf');
    if (!list.length) return;
    const fd = new FormData();
    list.forEach(f => fd.append('files', f));
    toast(`Uploading ${list.length} image(s)…`);
    try { const r = await api('POST', '/api/admin/media', fd); toast(r.length + ' image(s) uploaded'); setPage(0); load(); } catch (e) { fail(e); }
  };
  const data = res?.page;
  return (
    <>
      <PageHeader title="Image library" sub="All photos used on the website. Images are stored safely in the database."
        actions={<label className="btn pri"><Ic name="upload" /> Upload files<input type="file" accept="image/jpeg,image/png,image/webp,image/gif,application/pdf" multiple hidden onChange={e => { upload(e.target.files); e.target.value = ''; }} /></label>} />
      <label className={'dropzone' + (over ? ' over' : '')} style={{ marginBottom: 16 }}
        onDragOver={e => { e.preventDefault(); setOver(true); }} onDragLeave={() => setOver(false)} onDrop={e => { e.preventDefault(); setOver(false); upload(e.dataTransfer.files); }}>
        <Ic name="upload" /><div><b>Drop images or PDFs here</b> · JPG, PNG, WEBP, GIF or PDF · max 5 MB each · big photos are compressed automatically</div>
        <input type="file" accept="image/*,application/pdf" multiple hidden onChange={e => { upload(e.target.files); e.target.value = ''; }} />
      </label>
      <div className="toolbar">
        <Search value={q} onChange={setQ} placeholder="Search by file name" />
        {data && <span className="muted small">{data.totalElements} images · {kb(res.totalBytes)} used</span>}
      </div>
      {!data ? <Loading /> : data.content.length ? (
        <div className="mgrid">
          {data.content.map(m => (
            <button type="button" className="mitem" key={m.id} onClick={() => setOpen(m)}>
              {m.contentType === 'application/pdf' || isPdf(m.url) ? <div className="pdf-tile">PDF</div> : <img src={mediaUrl(m.url)} alt="" loading="lazy" />}
              <div className="meta">{m.fileName} · {kb(m.sizeBytes)}</div>
            </button>
          ))}
        </div>
      ) : <div className="card"><Empty icon="image">No images found.</Empty></div>}
      <Pager data={data} onPage={setPage} />
      {open && <MediaDetail item={open} onClose={() => setOpen(null)} onChanged={load} />}
    </>
  );
}

function MediaDetail({ item, onClose, onChanged }) {
  const { api, toast, fail, confirm } = useAdmin();
  const [usage, setUsage] = useState({ usedIn: [] });
  const [alt, setAlt] = useState(item.altText || '');
  const full = mediaUrl(item.url).startsWith('http') ? mediaUrl(item.url) : window.location.origin + item.url;
  useEffect(() => { api('GET', `/api/admin/media/${item.id}/usage`).then(setUsage, () => {}); }, [api, item.id]);
  const save = async () => {
    try { await api('PUT', '/api/admin/media/' + item.id, { altText: alt }); toast('Saved'); onClose(); onChanged(); } catch (e) { fail(e); }
  };
  const del = async () => {
    const used = usage.usedIn.length;
    if (!(await confirm(used ? `This image is used in ${used} place(s). Those places will show no photo. Delete anyway?` : 'Delete this image permanently?', { danger: true, ok: 'Delete' }))) return;
    try { await api('DELETE', `/api/admin/media/${item.id}?force=${used ? 'true' : 'false'}`); toast('Image deleted'); onClose(); onChanged(); } catch (e) { fail(e); }
  };
  const copy = async () => { try { await navigator.clipboard.writeText(full); toast('Link copied'); } catch { window.prompt('Copy this link:', full); } };
  return (
    <Modal title={item.fileName} size="wide" onClose={onClose}
      footer={<><button className="btn danger" style={{ marginRight: 'auto' }} onClick={del}><Ic name="trash" /> Delete</button><button className="btn" onClick={onClose}>Close</button><Btn className="pri" onClick={save}>Save</Btn></>}>
      <div className="grid2">
        <div>
          {item.contentType === 'application/pdf'
            ? <a className="btn" href={mediaUrl(item.url)} target="_blank" rel="noopener"><Ic name="file" /> Open PDF</a>
            : <img src={mediaUrl(item.url)} alt="" style={{ width: '100%', borderRadius: 10, border: '1px solid var(--line)', background: '#fff' }} />}
        </div>
        <div>
          <dl className="kv">
            <dt>Size</dt><dd>{kb(item.sizeBytes)}</dd>
            <dt>Type</dt><dd>{item.contentType}</dd>
            <dt>Uploaded</dt><dd>{fmtDate(item.createdAt)}</dd>
            <dt>Used in</dt><dd>{usage.usedIn.length ? usage.usedIn.map(u => <div key={u}>{u}</div>) : <span className="faint">Not used</span>}</dd>
          </dl>
          <Field label="Image link">
            <div style={{ display: 'flex', gap: 6 }}><input className="input" value={full} readOnly /><button type="button" className="btn" onClick={copy} aria-label="Copy link"><Ic name="copy" /></button></div>
          </Field>
          <Field label="Description (alt text)" help="Helps Google and visually impaired visitors.">
            <input className="input" maxLength={200} placeholder="e.g. Navy striped crew socks" value={alt} onChange={e => setAlt(e.target.value)} />
          </Field>
        </div>
      </div>
    </Modal>
  );
}
