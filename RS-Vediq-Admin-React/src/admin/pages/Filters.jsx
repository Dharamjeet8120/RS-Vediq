import { useCallback, useEffect, useState } from 'react';
import { useAdmin, PageHeader, Empty, Modal, Field, Btn, Switch, Loading, useSortable, useFormErrors } from '../ui';
import { Ic, DragHandle } from '../icons';

export default function Filters() {
  const { api, toast, fail, confirm } = useAdmin();
  const [cats, setCats] = useState(null);
  const [editing, setEditing] = useState(undefined);
  const load = useCallback(() => api('GET', '/api/admin/categories').then(setCats, fail), [api, fail]);
  useEffect(() => { load(); }, [load]);
  const { items, bind } = useSortable(cats || [], async ids => {
    try { await api('PUT', '/api/admin/categories/order', { ids }); toast('Order saved'); } catch (e) { fail(e); load(); }
  });
  const setActive = async (c, active) => {
    try { await api('PUT', '/api/admin/categories/' + c.id, { name: c.name, slug: c.slug, sortOrder: c.sortOrder, active }); toast('Saved'); load(); } catch (e) { fail(e); }
  };
  const remove = async c => {
    if (!(await confirm(<>Delete the filter <b>{c.name}</b>?</>, { danger: true, ok: 'Delete' }))) return;
    try { await api('DELETE', '/api/admin/categories/' + c.id); toast('Filter deleted'); load(); } catch (e) { fail(e); }
  };
  return (
    <>
      <PageHeader title="Product filters" sub="The filter buttons on the Products page (Men, Women, Kids…). Drag ⠿ to reorder."
        actions={<button className="btn pri" onClick={() => setEditing(null)}><Ic name="plus" /> Add filter</button>} />
      <div className="card"><div className="tbl-wrap">
        {!cats ? <Loading /> : !items.length ? <Empty icon="filter">No filters yet.</Empty> : (
          <table className="tbl">
            <thead><tr><th className="w1" /><th>Filter</th><th>Products</th><th className="w1">Live</th><th className="w1" /></tr></thead>
            <tbody>
              {items.map((c, i) => (
                <tr key={c.id} {...bind(c, i)}>
                  <td><DragHandle /></td>
                  <td><b>{c.name}</b></td>
                  <td>{c.productCount}</td>
                  <td><Switch checked={c.active} onChange={v => setActive(c, v)} /></td>
                  <td className="nowrap">
                    <button className="btn icon ghost" title="Edit" onClick={() => setEditing(c)}><Ic name="edit" /></button>
                    <button className="btn icon ghost danger" title="Delete" onClick={() => remove(c)}><Ic name="trash" /></button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div></div>
      {editing !== undefined && <FilterForm cat={editing} onClose={() => setEditing(undefined)} onSaved={load} />}
    </>
  );
}

function FilterForm({ cat, onClose, onSaved }) {
  const { api, toast } = useAdmin();
  const isNew = !cat;
  const [name, setName] = useState(cat?.name || '');
  const [active, setActive] = useState(cat ? cat.active : true);
  const [errors, showErrors] = useFormErrors();
  const save = async () => {
    try {
      await api(isNew ? 'POST' : 'PUT', isNew ? '/api/admin/categories' : '/api/admin/categories/' + cat.id, { name: name.trim(), sortOrder: cat?.sortOrder ?? null, active });
      toast('Saved');
      onClose();
      onSaved();
    } catch (e) { showErrors(e); }
  };
  return (
    <Modal title={isNew ? 'Add filter' : 'Edit filter'} size="narrow" onClose={onClose}
      footer={<><button className="btn" onClick={onClose}>Cancel</button><Btn className="pri" onClick={save}>Save</Btn></>}>
      <form onSubmit={e => { e.preventDefault(); save(); }}>
        <Field label="Filter name *" error={errors.name}><input className="input" maxLength={60} placeholder="e.g. Winter" value={name} onChange={e => setName(e.target.value)} /></Field>
        <div className="field"><Switch checked={active} onChange={setActive} label="Show on website" /></div>
      </form>
    </Modal>
  );
}
