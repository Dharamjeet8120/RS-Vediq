import { useCallback, useEffect, useMemo, useState } from 'react';
import { useAdmin, PageHeader, Tabs, Search, Empty, Modal, Field, Btn, Switch, ImageField, Loading, useSortable, useFormErrors } from '../ui';
import { Ic, DragHandle } from '../icons';
import { mediaUrl } from '../../lib/api';

export default function Designs() {
  const { api, toast, fail, confirm } = useAdmin();
  const [groups, setGroups] = useState([]);
  const [designs, setDesigns] = useState(null);
  const [gid, setGid] = useState(0);
  const [q, setQ] = useState('');
  const [sel, setSel] = useState(new Set());
  const [editing, setEditing] = useState(undefined);
  const [uploading, setUploading] = useState(false);
  const [managing, setManaging] = useState(false);

  const load = useCallback(async () => {
    try {
      const [g, d] = await Promise.all([api('GET', '/api/admin/design-groups'), api('GET', '/api/admin/designs')]);
      setGroups(g);
      setDesigns(d);
    } catch (e) { fail(e); }
  }, [api, fail]);
  useEffect(() => { load(); }, [load]);
  useEffect(() => { if (gid && !groups.some(g => g.id === gid)) setGid(0); }, [groups, gid]);

  const query = q.trim().toLowerCase();
  const list = useMemo(
    () => (designs || []).filter(d => (!gid || d.groupId === gid) && (!query || d.code.toLowerCase().includes(query) || (d.title || '').toLowerCase().includes(query))),
    [designs, gid, query]
  );
  const { items, bind } = useSortable(list, async ids => {
    try { await api('PUT', '/api/admin/designs/order', { ids }); toast('Order saved'); load(); } catch (e) { fail(e); load(); }
  }, { handle: false });
  const canDrag = !query && !sel.size;

  const toggle = id => setSel(s => { const n = new Set(s); n.has(id) ? n.delete(id) : n.add(id); return n; });
  const done = msg => { toast(msg); setSel(new Set()); load(); };
  const bulk = {
    show: async active => { try { await api('PUT', '/api/admin/designs/active', { ids: [...sel], active }); done(active ? 'Designs are live' : 'Designs hidden'); } catch (e) { fail(e); } },
    move: async groupId => { if (!groupId) return; try { await api('PUT', '/api/admin/designs/move?groupId=' + groupId, { ids: [...sel] }); done('Designs moved'); } catch (e) { fail(e); } },
    del: async () => {
      if (!(await confirm(`Delete ${sel.size} design(s)? Their photos stay in the Image library.`, { danger: true, ok: 'Delete' }))) return;
      try { await api('POST', '/api/admin/designs/delete', { ids: [...sel] }); done('Designs deleted'); } catch (e) { fail(e); }
    }
  };
  const addOne = async () => {
    if (!groups.length) return toast('Create a design group first (Manage groups).', 'err');
    try { const r = await api('GET', '/api/admin/designs/next-code'); setEditing({ code: r.code, groupId: gid || groups[0].id, imageUrl: '', active: true, isNew: true }); } catch (e) { fail(e); }
  };

  return (
    <>
      <PageHeader title="Design catalogue" sub="Numbered sock designs shown on the Products page. Click a design to edit; tick boxes for bulk actions; drag to reorder."
        actions={<>
          <button className="btn" onClick={() => setManaging(true)}><Ic name="blocks" /> Manage groups</button>
          <Btn onClick={addOne}><Ic name="plus" /> Add one design</Btn>
          <button className="btn pri" onClick={() => (groups.length ? setUploading(true) : toast('Create a design group first (Manage groups).', 'err'))}><Ic name="upload" /> Upload designs</button>
        </>} />
      <Tabs value={gid} onChange={g => { setGid(g); setSel(new Set()); }}
        items={[[0, 'All', (designs || []).length], ...groups.map(g => [g.id, <>{g.name}{!g.active && <> <span className="badge b-off">hidden</span></>}</>, g.designCount])]} />
      <div className="toolbar">
        <Search value={q} onChange={setQ} placeholder="Search design code" />
        <span className="muted small">{list.filter(d => d.active).length} live · {list.filter(d => !d.active).length} hidden</span>
      </div>
      {sel.size > 0 && (
        <div className="bulkbar">
          <b>{sel.size} selected</b><span style={{ flex: 1 }} />
          <button className="btn sm" onClick={() => bulk.show(true)}>Show</button>
          <button className="btn sm" onClick={() => bulk.show(false)}>Hide</button>
          <select aria-label="Move to group" value="" onChange={e => bulk.move(e.target.value)}>
            <option value="">Move to…</option>
            {groups.map(g => <option key={g.id} value={g.id}>{g.name}</option>)}
          </select>
          <button className="btn sm" onClick={bulk.del}><Ic name="trash" /> Delete</button>
          <button className="btn sm" onClick={() => setSel(new Set())}>Clear</button>
        </div>
      )}
      {!designs ? <Loading /> : !items.length ? (
        <div className="card"><Empty icon="grid">{query ? 'No design matches.' : 'No designs in this group yet. Use “Upload designs”.'}</Empty></div>
      ) : (
        <div className="dgrid">
          {items.map((d, i) => (
            <div key={d.id} className={'dcard' + (sel.has(d.id) ? ' sel' : '') + (d.active ? '' : ' off')} tabIndex={0} role="button" aria-label={'Edit ' + d.code}
              {...(canDrag ? bind(d, i) : {})}
              onClick={e => (e.target.closest('.ck') || e.shiftKey || e.ctrlKey || e.metaKey || sel.size ? toggle(d.id) : setEditing(d))}
              onKeyDown={e => { if (e.key === 'Enter') setEditing(d); if (e.key === ' ') { e.preventDefault(); toggle(d.id); } }}>
              <span className="ck" role="checkbox" aria-checked={sel.has(d.id)} aria-label={'Select ' + d.code}><Ic name="check" /></span>
              {!d.active && <span className="off-tag badge b-off">Hidden</span>}
              <img src={mediaUrl(d.imageUrl)} alt="" loading="lazy" draggable="false" />
              <div className="meta"><b>{d.code}</b>{!gid && <span className="faint small">{d.groupName}</span>}</div>
            </div>
          ))}
        </div>
      )}
      {editing && <DesignForm design={editing} groups={groups} onClose={() => setEditing(undefined)} onSaved={load} />}
      {uploading && <UploadDesigns groups={groups} gid={gid} onClose={() => setUploading(false)} onSaved={load} />}
      {managing && <ManageGroups onClose={() => { setManaging(false); load(); }} />}
    </>
  );
}

function DesignForm({ design, groups, onClose, onSaved }) {
  const { api, toast, fail, confirm } = useAdmin();
  const isNew = !!design.isNew;
  const [f, setF] = useState({ code: design.code, groupId: design.groupId, title: design.title || '', colours: design.colours || '', imageUrl: design.imageUrl || '', active: design.active !== false });
  const [errors, showErrors] = useFormErrors();
  const set = k => e => setF({ ...f, [k]: e.target.value });
  const save = async () => {
    if (!f.imageUrl) return toast('Choose a photo for the design', 'err');
    try {
      await api(isNew ? 'POST' : 'PUT', isNew ? '/api/admin/designs' : '/api/admin/designs/' + design.id, { ...f, code: f.code.trim(), groupId: Number(f.groupId), sortOrder: design.sortOrder ?? null });
      toast('Design saved');
      onClose();
      onSaved();
    } catch (e) { showErrors(e); }
  };
  const del = async () => {
    if (!(await confirm(`Delete design ${design.code}?`, { danger: true, ok: 'Delete' }))) return;
    try { await api('DELETE', '/api/admin/designs/' + design.id); toast('Design deleted'); onClose(); onSaved(); } catch (e) { fail(e); }
  };
  return (
    <Modal title={isNew ? 'Add design' : 'Edit design ' + design.code} onClose={onClose}
      footer={<>{!isNew && <button className="btn danger" style={{ marginRight: 'auto' }} onClick={del}><Ic name="trash" /> Delete</button>}
        <button className="btn" onClick={onClose}>Cancel</button><Btn className="pri" onClick={save}>Save</Btn></>}>
      <div className="grid2">
        <div>
          <Field label="Design code *" help="Buyers quote this number in their enquiry." error={errors.code}><input className="input" maxLength={30} value={f.code} onChange={set('code')} /></Field>
          <Field label="Group *">
            <select className="input" value={f.groupId} onChange={set('groupId')}>{groups.map(g => <option key={g.id} value={g.id}>{g.name}</option>)}</select>
          </Field>
          <Field label="Title (optional)"><input className="input" maxLength={150} placeholder="e.g. Argyle ankle socks" value={f.title} onChange={set('title')} /></Field>
          <Field label="Colours (optional)" help="Shown as colour filter buttons on the website."><input className="input" maxLength={200} placeholder="Navy, grey, black" value={f.colours} onChange={set('colours')} /></Field>
          <div className="field"><Switch checked={f.active} onChange={v => setF({ ...f, active: v })} label="Live on website" /></div>
        </div>
        <div>
          <Field label="Photo *"><ImageField value={f.imageUrl} onChange={u => setF(x => ({ ...x, imageUrl: u }))} /></Field>
          {f.imageUrl && <img src={mediaUrl(f.imageUrl)} alt="" style={{ width: '100%', borderRadius: 10, border: '1px solid var(--line)' }} />}
        </div>
      </div>
    </Modal>
  );
}

function UploadDesigns({ groups, gid, onClose, onSaved }) {
  const { api, toast, fail } = useAdmin();
  const [files, setFiles] = useState([]);
  const [groupId, setGroupId] = useState(gid || groups[0].id);
  const [over, setOver] = useState(false);
  const previews = useMemo(() => files.map(f => URL.createObjectURL(f)), [files]);
  useEffect(() => () => previews.forEach(u => URL.revokeObjectURL(u)), [previews]);
  const add = list => setFiles(cur => [...cur, ...[...list].filter(f => f.type.startsWith('image/'))].slice(0, 50));
  const go = async () => {
    const fd = new FormData();
    files.forEach(f => fd.append('files', f));
    try {
      const created = await api('POST', '/api/admin/designs/upload?groupId=' + groupId, fd);
      toast(`${created.length} design(s) added: ${created[0].code}${created.length > 1 ? ' – ' + created[created.length - 1].code : ''}`);
      onClose();
      onSaved();
    } catch (e) { fail(e); }
  };
  return (
    <Modal title="Upload designs" size="wide" onClose={onClose}
      footer={<><span className="muted small" style={{ marginRight: 'auto' }}>{files.length ? files.length + ' photo(s) ready' : ''}</span>
        <button className="btn" onClick={onClose}>Cancel</button><Btn className="pri" disabled={!files.length} onClick={go}>Upload</Btn></>}>
      <p className="muted" style={{ marginTop: 0 }}>Each photo becomes a new design with the next free code. JPG, PNG or WEBP, max 5 MB each, up to 50 at a time.</p>
      <Field label="Add to group">
        <select className="input" value={groupId} onChange={e => setGroupId(e.target.value)}>{groups.map(g => <option key={g.id} value={g.id}>{g.name}</option>)}</select>
      </Field>
      <label className={'dropzone' + (over ? ' over' : '')} onDragOver={e => { e.preventDefault(); setOver(true); }} onDragLeave={() => setOver(false)}
        onDrop={e => { e.preventDefault(); setOver(false); add(e.dataTransfer.files); }}>
        <Ic name="upload" /><div><b>Drop photos here</b> or click to choose</div>
        <input type="file" accept="image/jpeg,image/png,image/webp,image/gif" multiple hidden onChange={e => { add(e.target.files); e.target.value = ''; }} />
      </label>
      <div className="imglist" style={{ marginTop: 14 }}>
        {previews.map((u, i) => (
          <div className="it" key={u}><img src={u} alt="" /><button type="button" aria-label="Remove" onClick={() => setFiles(f => f.filter((_, j) => j !== i))}>×</button></div>
        ))}
      </div>
    </Modal>
  );
}

function ManageGroups({ onClose }) {
  const { api, toast, fail, confirm } = useAdmin();
  const [gs, setGs] = useState(null);
  const [prompt, setPrompt] = useState(null); // { title, value, group? }
  const load = useCallback(() => api('GET', '/api/admin/design-groups').then(setGs, fail), [api, fail]);
  useEffect(() => { load(); }, [load]);
  const { items, bind } = useSortable(gs || [], async ids => {
    try { await api('PUT', '/api/admin/design-groups/order', { ids }); toast('Order saved'); } catch (e) { fail(e); }
  });
  const saveName = async name => {
    const g = prompt.group;
    try {
      if (g) await api('PUT', '/api/admin/design-groups/' + g.id, { name, sortOrder: g.sortOrder, active: g.active });
      else await api('POST', '/api/admin/design-groups', { name, active: true });
      toast(g ? 'Renamed' : 'Group added');
      setPrompt(null);
      load();
    } catch (e) { fail(e); }
  };
  const setActive = async (g, active) => {
    try { await api('PUT', '/api/admin/design-groups/' + g.id, { name: g.name, sortOrder: g.sortOrder, active }); toast('Saved'); load(); } catch (e) { fail(e); }
  };
  const del = async g => {
    if (!(await confirm(<>Delete the group <b>{g.name}</b>?</>, { danger: true, ok: 'Delete' }))) return;
    try { await api('DELETE', '/api/admin/design-groups/' + g.id); toast('Group deleted'); load(); } catch (e) { fail(e); }
  };
  return (
    <Modal title="Design groups" onClose={onClose}
      footer={<><button className="btn" onClick={() => setPrompt({ title: 'New design group', value: '' })}><Ic name="plus" /> Add group</button><span style={{ flex: 1 }} /><button className="btn pri" onClick={onClose}>Done</button></>}>
      {!gs ? <Loading /> : !items.length ? <div className="empty">No groups yet.</div> : (
        <table className="tbl"><tbody>
          {items.map((g, i) => (
            <tr key={g.id} {...bind(g, i)}>
              <td className="w1"><DragHandle /></td>
              <td><b>{g.name}</b><div className="small muted">{g.designCount} designs</div></td>
              <td className="w1"><Switch checked={g.active} onChange={v => setActive(g, v)} /></td>
              <td className="w1 nowrap">
                <button className="btn icon ghost" title="Rename" onClick={() => setPrompt({ title: 'Rename group', value: g.name, group: g })}><Ic name="edit" /></button>
                <button className="btn icon ghost danger" title="Delete" onClick={() => del(g)}><Ic name="trash" /></button>
              </td>
            </tr>
          ))}
        </tbody></table>
      )}
      {prompt && <NamePrompt {...prompt} onClose={() => setPrompt(null)} onSave={saveName} />}
    </Modal>
  );
}

function NamePrompt({ title, value, onClose, onSave }) {
  const [v, setV] = useState(value);
  const ok = () => v.trim() && onSave(v.trim());
  return (
    <Modal title={title} size="narrow" onClose={onClose} footer={<><button className="btn" onClick={onClose}>Cancel</button><Btn className="pri" onClick={ok}>Save</Btn></>}>
      <form onSubmit={e => { e.preventDefault(); ok(); }}>
        <Field label="Name"><input className="input" maxLength={80} placeholder="e.g. Winter socks" value={v} onChange={e => setV(e.target.value)} /></Field>
      </form>
    </Modal>
  );
}
