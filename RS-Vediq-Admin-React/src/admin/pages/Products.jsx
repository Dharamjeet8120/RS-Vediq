import { useCallback, useEffect, useMemo, useState } from 'react';
import { useAdmin, PageHeader, Search, Empty, Modal, Field, Btn, Switch, ImageField, Loading, useSortable, useFormErrors } from '../ui';
import { Ic, I, DragHandle } from '../icons';
import { mediaUrl } from '../../lib/api';

const STAR_ON = I.star.replace('<path', '<path fill="currentColor"');

/** Everything the server needs to save a product. */
const payload = (p, over = {}) => ({
  name: p.name, slug: p.slug, description: p.description, material: p.material, sizes: p.sizes, packing: p.packing,
  imageUrl: p.imageUrl, imageFit: p.imageFit, featured: p.featured, sortOrder: p.sortOrder, active: p.active,
  categoryIds: (p.categories || []).map(c => c.id), gallery: p.gallery || [], priceInr: p.priceInr, priceUsd: p.priceUsd,
  priceUnit: p.priceUnit, moq: p.moq, nameHi: p.nameHi, descriptionHi: p.descriptionHi, ...over
});

export default function Products() {
  const { api, toast, fail, confirm } = useAdmin();
  const [products, setProducts] = useState(null);
  const [cats, setCats] = useState([]);
  const [q, setQ] = useState('');
  const [editing, setEditing] = useState(undefined); // undefined = closed, null = new, object = edit

  const load = useCallback(async () => {
    try {
      const [p, c] = await Promise.all([api('GET', '/api/admin/products'), api('GET', '/api/admin/categories')]);
      setProducts(p);
      setCats(c);
      return p;
    } catch (e) { fail(e); }
  }, [api, fail]);
  useEffect(() => { load(); }, [load]);

  const query = q.trim().toLowerCase();
  const list = useMemo(() => (products || []).filter(p => !query || (p.name + ' ' + (p.description || '')).toLowerCase().includes(query)), [products, query]);
  const { items, bind } = useSortable(list, async ids => {
    try { await api('PUT', '/api/admin/products/order', { ids }); toast('Order saved'); load(); } catch (e) { fail(e); load(); }
  });

  const update = (p, patch) => setProducts(ps => ps.map(x => (x.id === p.id ? { ...x, ...patch } : x)));
  const setActive = async (p, active) => {
    update(p, { active });
    try { await api('PUT', '/api/admin/products/active', { ids: [p.id], active }); toast(active ? 'Product is live on the website' : 'Product hidden from the website'); }
    catch (e) { update(p, { active: !active }); fail(e); }
  };
  const toggleFeatured = async p => {
    try { const upd = await api('PUT', '/api/admin/products/' + p.id, payload(p, { featured: !p.featured })); update(p, upd); toast(upd.featured ? 'Shown on home page' : 'Removed from home page'); } catch (e) { fail(e); }
  };
  const duplicate = async p => {
    try { const c = await api('POST', `/api/admin/products/${p.id}/duplicate`); toast('Copy created (hidden until you switch it on)'); const all = await load(); setEditing((all || []).find(x => x.id === c.id) || c); } catch (e) { fail(e); }
  };
  const remove = async p => {
    if (!(await confirm(<>Delete <b>{p.name}</b>? This cannot be undone. Tip: switch it off instead to hide it.</>, { danger: true, ok: 'Delete' }))) return;
    try { await api('DELETE', '/api/admin/products/' + p.id); toast('Product deleted'); load(); } catch (e) { fail(e); }
  };

  return (
    <>
      <PageHeader title="Products" sub="The product cards on the Products page. Drag ⠿ to change the order. ★ = shown on the home page."
        actions={<button className="btn pri" onClick={() => setEditing(null)}><Ic name="plus" /> Add product</button>} />
      <div className="toolbar"><Search value={q} onChange={setQ} placeholder="Search products" /></div>
      <div className="card"><div className="tbl-wrap">
        {!products ? <Loading /> : !items.length ? <Empty icon="sock">{query ? 'No product matches.' : 'No products yet.'}</Empty> : (
          <table className="tbl">
            <thead><tr><th className="w1" /><th className="w1">Photo</th><th>Product</th><th>Filters</th><th className="w1">Home</th><th className="w1">Live</th><th className="w1" /></tr></thead>
            <tbody>
              {items.map((p, i) => (
                <tr key={p.id} {...(query ? {} : bind(p, i))}>
                  <td>{!query && <DragHandle />}</td>
                  <td>{p.imageUrl ? <img className={'thumb' + (p.imageFit ? ' fit' : '')} src={mediaUrl(p.imageUrl)} alt="" loading="lazy" /> : <div className="thumb" />}</td>
                  <td style={{ cursor: 'pointer' }} onClick={() => setEditing(p)}>
                    <b>{p.name}</b>{(p.gallery || []).length > 0 && <> <span className="badge b-blue">+{p.gallery.length} photos</span></>}
                    <div className="small muted" style={{ maxWidth: '52ch' }}>{(p.description || '').slice(0, 110)}{(p.description || '').length > 110 ? '…' : ''}</div>
                  </td>
                  <td>{p.categories.length ? p.categories.map(c => <span className="tag" key={c.id}>{c.name}</span>) : <span className="faint small">—</span>}</td>
                  <td>
                    <button className="btn icon ghost" title={p.featured ? 'Shown on home page – click to remove' : 'Click to show on home page'} style={{ color: p.featured ? 'var(--gold)' : '#c3cad6' }} onClick={() => toggleFeatured(p)}>
                      <svg viewBox="0 0 24 24" aria-hidden="true" dangerouslySetInnerHTML={{ __html: p.featured ? STAR_ON : I.star }} />
                    </button>
                  </td>
                  <td><Switch checked={p.active} onChange={v => setActive(p, v)} /></td>
                  <td className="nowrap">
                    <button className="btn icon ghost" title="Edit" onClick={() => setEditing(p)}><Ic name="edit" /></button>
                    <button className="btn icon ghost" title="Duplicate" onClick={() => duplicate(p)}><Ic name="copy" /></button>
                    <button className="btn icon ghost danger" title="Delete" onClick={() => remove(p)}><Ic name="trash" /></button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div></div>
      {editing !== undefined && <ProductForm product={editing} cats={cats} onClose={() => setEditing(undefined)} onSaved={load} />}
    </>
  );
}

function ProductForm({ product, cats, onClose, onSaved }) {
  const { api, toast, pickMedia } = useAdmin();
  const isNew = !product;
  const p = product || { name: '', active: true, featured: false, imageFit: false, categories: [], gallery: [] };
  const [f, setF] = useState({
    name: p.name || '', slug: p.slug || '', description: p.description || '', material: p.material || '', sizes: p.sizes || '', packing: p.packing || '',
    imageUrl: p.imageUrl || '', imageFit: !!p.imageFit, featured: !!p.featured, active: p.active !== false,
    categoryIds: (p.categories || []).map(c => c.id), gallery: [...(p.gallery || [])],
    priceInr: p.priceInr ?? '', priceUsd: p.priceUsd ?? '', priceUnit: p.priceUnit || 'pair', moq: p.moq || '', nameHi: p.nameHi || '', descriptionHi: p.descriptionHi || ''
  });
  const [errors, showErrors, setErrors] = useFormErrors();
  const set = k => e => setF({ ...f, [k]: e.target.value });

  const addPhotos = async () => {
    const urls = await pickMedia({ multiple: true, title: 'Add product photos' });
    if (urls) setF(x => ({ ...x, gallery: [...new Set([...x.gallery, ...urls])].slice(0, 12) }));
  };
  const save = async () => {
    if (!f.name.trim()) return setErrors({ name: 'Product name is required' });
    const body = {
      ...f, name: f.name.trim(), slug: f.slug.trim() || null, imageUrl: f.imageUrl || null, sortOrder: p.sortOrder ?? null,
      priceInr: f.priceInr === '' ? null : Number(f.priceInr), priceUsd: f.priceUsd === '' ? null : Number(f.priceUsd),
      priceUnit: f.priceUnit.trim() || null, moq: f.moq.trim() || null, nameHi: f.nameHi.trim() || null, descriptionHi: f.descriptionHi.trim() || null
    };
    try {
      await api(isNew ? 'POST' : 'PUT', isNew ? '/api/admin/products' : '/api/admin/products/' + p.id, body);
      toast(isNew ? 'Product added' : 'Product saved');
      onClose();
      onSaved();
    } catch (e) { showErrors(e); }
  };

  return (
    <Modal title={isNew ? 'Add product' : 'Edit product'} size="wide" onClose={onClose}
      footer={<><button className="btn" onClick={onClose}>Cancel</button><Btn className="pri" onClick={save}>{isNew ? 'Add product' : 'Save changes'}</Btn></>}>
      <div className="grid2">
        <div>
          <Field label="Product name *" error={errors.name}><input className="input" maxLength={120} value={f.name} onChange={set('name')} /></Field>
          <Field label="Description" help="Shown on the product card." error={errors.description}><textarea className="input" maxLength={1000} rows={4} value={f.description} onChange={set('description')} /></Field>
          <Field label="Material"><input className="input" maxLength={200} placeholder="Combed cotton / nylon / spandex" value={f.material} onChange={set('material')} /></Field>
          <div className="grid2">
            <Field label="Sizes"><input className="input" maxLength={200} placeholder="Free size, UK 6–11" value={f.sizes} onChange={set('sizes')} /></Field>
            <Field label="Packing"><input className="input" maxLength={200} placeholder="3 or 5-pair packs" value={f.packing} onChange={set('packing')} /></Field>
          </div>
          <div className="card" style={{ padding: '14px 14px 2px', marginBottom: 16, background: '#fafbfd' }}>
            <div className="lbl" style={{ marginBottom: 8 }}><Ic name="key" className="mini" /> Wholesale price — only approved buyers who log in see this</div>
            <div className="grid2">
              <Field label="Price ₹ (India)" error={errors.priceInr}><input className="input" type="number" min="0" step="0.01" placeholder="e.g. 38" value={f.priceInr} onChange={set('priceInr')} /></Field>
              <Field label="Price $ (export)" error={errors.priceUsd}><input className="input" type="number" min="0" step="0.01" placeholder="e.g. 0.55" value={f.priceUsd} onChange={set('priceUsd')} /></Field>
            </div>
            <div className="grid2">
              <Field label="Per">
                <input className="input" maxLength={30} list="pu" value={f.priceUnit} onChange={set('priceUnit')} />
                <datalist id="pu"><option>pair</option><option>dozen</option><option>pack</option></datalist>
              </Field>
              <Field label="Minimum order"><input className="input" maxLength={60} placeholder="1,200 pairs" value={f.moq} onChange={set('moq')} /></Field>
            </div>
          </div>
          <details className="hi-box" open={!!(p.nameHi || p.descriptionHi)}>
            <summary>हिंदी — Hindi name &amp; description (optional)</summary>
            <Field label="नाम (Hindi name)"><input className="input" maxLength={120} lang="hi" value={f.nameHi} onChange={set('nameHi')} /></Field>
            <Field label="विवरण (Hindi description)" help="Empty = English text is shown in Hindi mode."><textarea className="input" maxLength={1000} rows={3} lang="hi" value={f.descriptionHi} onChange={set('descriptionHi')} /></Field>
          </details>
        </div>
        <div>
          <Field label="Photo"><ImageField value={f.imageUrl} fit={f.imageFit} onChange={u => setF(x => ({ ...x, imageUrl: u }))} /></Field>
          <div className="field"><Switch checked={f.imageFit} onChange={v => setF({ ...f, imageFit: v })} label="Show whole photo (for wide / group photos)" /></div>
          <Field label={<>More photos <span className="faint small">(shown when a buyer opens the product)</span></>}>
            <div className="imglist">
              {f.gallery.map((u, i) => (
                <div className="it" key={u}><img src={mediaUrl(u)} alt="" /><button type="button" aria-label="Remove" onClick={() => setF(x => ({ ...x, gallery: x.gallery.filter((_, j) => j !== i) }))}>×</button></div>
              ))}
              {f.gallery.length < 12 && <button type="button" className="btn" style={{ width: 74, height: 74 }} title="Add photos" onClick={addPhotos}><Ic name="plus" /></button>}
            </div>
          </Field>
          <Field label="Filters">
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: '8px 16px' }}>
              {cats.length ? cats.map(c => (
                <label className="check" key={c.id}>
                  <input type="checkbox" checked={f.categoryIds.includes(c.id)} onChange={e => setF(x => ({ ...x, categoryIds: e.target.checked ? [...x.categoryIds, c.id] : x.categoryIds.filter(id => id !== c.id) }))} />
                  {c.name}
                </label>
              )) : <span className="muted small">No filters yet — add them in Product filters.</span>}
            </div>
          </Field>
          <div className="field"><Switch checked={f.featured} onChange={v => setF({ ...f, featured: v })} label="Show on home page (Our range)" /></div>
          <div className="field"><Switch checked={f.active} onChange={v => setF({ ...f, active: v })} label="Live on website" /></div>
          <Field label="URL name" help="Leave empty to create it from the name." error={errors.slug}><input className="input" maxLength={140} placeholder="auto from name" value={f.slug} onChange={set('slug')} /></Field>
        </div>
      </div>
    </Modal>
  );
}
