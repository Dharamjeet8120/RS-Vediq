import { useCallback, useEffect, useState } from 'react';
import { useAdmin, PageHeader, Empty, Modal, Field, Btn, Switch, Loading, useSortable, useFormErrors } from '../ui';
import { Ic, DragHandle } from '../icons';

export default function Sections({ query }) {
  const { api, toast, fail, confirm } = useAdmin();
  const [meta, setMeta] = useState(null);
  const [cur, setCur] = useState(query.get('s') || '');
  const [items, setItems] = useState(null);
  const [editing, setEditing] = useState(undefined);

  const loadMeta = useCallback(() => api('GET', '/api/admin/content/sections').then(m => { setMeta(m); setCur(c => c || m.sections[0].key); }, fail), [api, fail]);
  const load = useCallback(() => cur && api('GET', '/api/admin/content?section=' + cur).then(setItems, fail), [api, fail, cur]);
  useEffect(() => { loadMeta(); }, [loadMeta]);
  useEffect(() => { setItems(null); load(); }, [load]);
  const reload = () => { load(); loadMeta(); };

  const { items: ordered, bind } = useSortable(items || [], async ids => {
    try { await api('PUT', '/api/admin/content/order', { ids }); toast('Order saved'); } catch (e) { fail(e); load(); }
  });
  if (!meta) return <Loading />;
  const def = meta.sections.find(s => s.key === cur) || meta.sections[0];

  const setActive = async (c, active) => {
    try { await api('PUT', '/api/admin/content/' + c.id, { ...c, section: cur, active }); toast(active ? 'Shown on website' : 'Hidden from website'); load(); } catch (e) { fail(e); }
  };
  const del = async c => {
    if (!(await confirm(`Delete “${c.title}”?`, { danger: true, ok: 'Delete' }))) return;
    try { await api('DELETE', '/api/admin/content/' + c.id); toast('Deleted'); reload(); } catch (e) { fail(e); }
  };

  let lastPage = '';
  return (
    <>
      <PageHeader title="Page sections" sub="Cards, steps, lists and tables that repeat on the website. Add, edit, hide or drag ⠿ to reorder." />
      <div className="cms">
        <div className="card seclist">
          {meta.sections.map(s => {
            const head = s.page !== lastPage ? <div className="pg">{(lastPage = s.page)}</div> : null;
            return (
              <span key={s.key} style={{ display: 'contents' }}>
                {head}
                <button className={s.key === def.key ? 'on' : ''} onClick={() => setCur(s.key)}><span>{s.label}</span><i>{s.count}</i></button>
              </span>
            );
          })}
        </div>
        <div className="card">
          <div className="hd">
            <h2>{def.label}</h2>
            <span className="badge b-blue">{def.page} page</span>
            <button className="btn sm pri" onClick={() => setEditing(null)}><Ic name="plus" /> Add item</button>
          </div>
          {!items ? <Loading /> : !ordered.length ? <Empty icon="blocks">No items. This block is hidden on the website until you add one.</Empty> : (
            <div>
              {ordered.map((c, i) => (
                <div key={c.id} className={'citem' + (c.active ? '' : ' off')} {...bind(c, i)}>
                  <DragHandle />
                  {def.usesIcon && <span className="ci"><Ic name={c.icon} /></span>}
                  <div className="tx" onDoubleClick={() => setEditing(c)}>
                    <b>{c.title}</b>
                    {c.body && <p>{c.body}</p>}
                    {c.linkLabel && <p className="small">→ {c.linkLabel} <span className="faint">({c.linkUrl || ''})</span></p>}
                  </div>
                  <Switch checked={c.active} onChange={v => setActive(c, v)} />
                  <button className="btn icon ghost" title="Edit" onClick={() => setEditing(c)}><Ic name="edit" /></button>
                  <button className="btn icon ghost danger" title="Delete" onClick={() => del(c)}><Ic name="trash" /></button>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
      {editing !== undefined && <ItemForm item={editing} def={def} icons={meta.icons} onClose={() => setEditing(undefined)} onSaved={reload} />}
    </>
  );
}

function ItemForm({ item, def, icons, onClose, onSaved }) {
  const { api, toast } = useAdmin();
  const isNew = !item;
  const c = item || { title: '', body: '', icon: def.usesIcon ? icons[0] : null, active: true };
  const [f, setF] = useState({ title: c.title || '', body: c.body || '', icon: c.icon, linkLabel: c.linkLabel || '', linkUrl: c.linkUrl || '', titleHi: c.titleHi || '', bodyHi: c.bodyHi || '', active: c.active !== false });
  const [errors, showErrors, setErrors] = useFormErrors();
  const set = k => e => setF({ ...f, [k]: e.target.value });
  const save = async () => {
    if (!f.title.trim()) return setErrors({ title: 'This field is required' });
    const body = {
      section: def.key, title: f.title.trim(), body: def.bodyLabel ? f.body : null, icon: def.usesIcon ? f.icon : null,
      linkLabel: def.usesLink ? f.linkLabel : null, linkUrl: def.usesLink ? f.linkUrl : null, active: f.active, sortOrder: c.sortOrder ?? null,
      titleHi: f.titleHi.trim() || null, bodyHi: def.bodyLabel ? f.bodyHi.trim() || null : null
    };
    try {
      await api(isNew ? 'POST' : 'PUT', isNew ? '/api/admin/content' : '/api/admin/content/' + c.id, body);
      toast('Saved');
      onClose();
      onSaved();
    } catch (e) { showErrors(e); }
  };
  return (
    <Modal title={(isNew ? 'Add to ' : 'Edit · ') + def.label} onClose={onClose}
      footer={<><button className="btn" onClick={onClose}>Cancel</button><Btn className="pri" onClick={save}>Save</Btn></>}>
      <Field label={def.titleLabel + ' *'} error={errors.title}><input className="input" maxLength={200} value={f.title} onChange={set('title')} /></Field>
      {def.bodyLabel && <Field label={def.bodyLabel} error={errors.body}><textarea className="input" rows={3} maxLength={2000} value={f.body} onChange={set('body')} /></Field>}
      {def.usesIcon && (
        <Field label="Icon">
          <div className="ico-pick">
            {icons.map(n => <button type="button" key={n} title={n} className={n === f.icon ? 'on' : ''} onClick={() => setF({ ...f, icon: n })}><Ic name={n} /></button>)}
          </div>
        </Field>
      )}
      {def.usesLink && (
        <div className="grid2">
          <Field label="Link text"><input className="input" maxLength={80} placeholder="Details →" value={f.linkLabel} onChange={set('linkLabel')} /></Field>
          <Field label="Link to" help="A page like #export, or a full https:// link" error={errors.linkUrl}><input className="input" maxLength={300} placeholder="#wholesale" value={f.linkUrl} onChange={set('linkUrl')} /></Field>
        </div>
      )}
      <details className="hi-box" open={!!(c.titleHi || c.bodyHi)}>
        <summary>हिंदी — Hindi text (optional)</summary>
        <Field label={def.titleLabel + ' (हिंदी)'}><input className="input" maxLength={200} lang="hi" value={f.titleHi} onChange={set('titleHi')} /></Field>
        {def.bodyLabel && <Field label={def.bodyLabel + ' (हिंदी)'}><textarea className="input" rows={3} maxLength={2000} lang="hi" value={f.bodyHi} onChange={set('bodyHi')} /></Field>}
      </details>
      <div className="field"><Switch checked={f.active} onChange={v => setF({ ...f, active: v })} label="Show on website" /></div>
    </Modal>
  );
}
