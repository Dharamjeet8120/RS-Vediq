import { useEffect, useState } from 'react';
import { useAdmin, PageHeader, Tabs, Field, Btn, Switch, ImageField, Loading } from '../ui';
import { Ic } from '../icons';
import { mediaUrl, siteUrl } from '../../lib/api';
import { setBlocker } from '../../lib/router';
import { lines } from '../../lib/util';

const GROUPS = ['General', 'Home', 'Products', 'Wholesale', 'Export', 'OEM', 'About', 'Contact', 'Documents', 'Language', 'SEO', 'Notifications'];
const GROUP_PAGE = { Home: '/', Products: '/products', Wholesale: '/wholesale', Export: '/export', OEM: '/oem', About: '/about', Contact: '/contact' };
const NOTE = {
  Notifications: 'These settings are private and never shown on the website. Email alerts also need the MAIL_HOST settings on the server (see README).',
  SEO: 'This is what Google shows for your website.',
  Language: 'Switch on Hindi to show an English / हिंदी button on the website. Hindi texts are entered under each field (open “हिंदी”) on the other tabs, in Page sections and in Products. Where no Hindi text is given, English is shown.',
  Documents: 'Printed on every quotation: company details, bank details and default terms.'
};

export default function Texts({ query }) {
  const { api, toast, fail, pickMedia } = useAdmin();
  const [all, setAll] = useState(null);
  const [tab, setTab] = useState(query.get('tab') || 'General');
  const [dirty, setDirty] = useState({});
  const [dirtyHi, setDirtyHi] = useState({});
  const n = Object.keys(dirty).length + Object.keys(dirtyHi).length;

  useEffect(() => { api('GET', '/api/admin/settings').then(setAll, fail); }, [api, fail]);
  // ask before leaving with unsaved changes
  useEffect(() => {
    setBlocker(n ? () => true : null);
    const warn = e => { if (n) { e.preventDefault(); e.returnValue = ''; } };
    window.addEventListener('beforeunload', warn);
    return () => window.removeEventListener('beforeunload', warn);
  }, [n]);
  useEffect(() => () => setBlocker(null), []);

  if (!all) return <Loading />;
  const orig = k => all.find(s => s.key === k) || {};
  const val = k => (k in dirty ? dirty[k] : orig(k).value) || '';
  const valHi = k => (k in dirtyHi ? dirtyHi[k] : orig(k).valueHi) || '';
  const change = (setter, field) => (k, v) => setter(d => {
    const x = { ...d };
    if (v === (orig(k)[field] || '')) delete x[k];
    else x[k] = v;
    return x;
  });
  const set = change(setDirty, 'value');
  const setHi = change(setDirtyHi, 'valueHi');

  const save = async () => {
    try {
      setAll(await api('PUT', '/api/admin/settings', { values: dirty, valuesHi: dirtyHi }));
      setDirty({});
      setDirtyHi({});
      toast('Saved — the website is updated');
    } catch (e) { fail(e); }
  };

  const hindiBox = s =>
    ['TEXT', 'TEXTAREA', 'LINES'].includes(s.inputType) && !['SEO', 'Notifications', 'Documents'].includes(tab) && !/(email|phone|whatsapp|url|link|map|analytics|gst|iec)/i.test(s.key) ? (
      <details className="hi-box" open={!!valHi(s.key)}>
        <summary>हिंदी {valHi(s.key) ? '✓' : ''}</summary>
        {s.inputType === 'TEXT'
          ? <input className="input" lang="hi" value={valHi(s.key)} onChange={e => setHi(s.key, e.target.value)} />
          : <textarea className="input" lang="hi" rows={3} value={valHi(s.key)} onChange={e => setHi(s.key, e.target.value)} />}
      </details>
    ) : null;

  const renderField = s => {
    const v = val(s.key);
    switch (s.inputType) {
      case 'TEXTAREA':
        return <Field key={s.key} label={s.label} help={s.help}><textarea className="input" rows={3} value={v} onChange={e => set(s.key, e.target.value)} />{hindiBox(s)}</Field>;
      case 'LINES':
        return <Field key={s.key} label={s.label} help={s.help || 'Write each item on a new line.'}><textarea className="input" rows={4} value={v} onChange={e => set(s.key, e.target.value)} />{hindiBox(s)}</Field>;
      case 'IMAGE':
        return <Field key={s.key} label={s.label} help={s.help}><ImageField value={v} onChange={u => set(s.key, u)} /></Field>;
      case 'IMAGES': {
        const list = lines(v);
        return (
          <Field key={s.key} label={s.label} help={s.help}>
            <div className="imglist">
              {list.map((u, i) => (
                <div className="it" key={u + i}><img src={mediaUrl(u)} alt="" /><button type="button" aria-label="Remove" onClick={() => set(s.key, list.filter((_, j) => j !== i).join('\n'))}>×</button></div>
              ))}
              <button type="button" className="btn" style={{ width: 74, height: 74 }} title="Add photos"
                onClick={async () => { const urls = await pickMedia({ multiple: true }); if (urls?.length) set(s.key, [...list, ...urls].join('\n')); }}><Ic name="plus" /></button>
            </div>
          </Field>
        );
      }
      case 'FILE':
        return (
          <Field key={s.key} label={s.label} help={s.help}>
            <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
              {v ? <a className="btn sm" href={mediaUrl(v)} target="_blank" rel="noopener"><Ic name="file" /> {v.split('/').pop()}</a> : <span className="faint small">No file chosen</span>}
              <button type="button" className="btn sm" onClick={async () => { const u = await pickMedia({ files: true, title: 'Choose a file (PDF or image)' }); if (u) set(s.key, u); }}><Ic name="upload" /> Choose file</button>
              {v && <button type="button" className="btn sm ghost danger" onClick={() => set(s.key, '')}>Remove</button>}
            </div>
          </Field>
        );
      case 'BOOLEAN':
        return <Field key={s.key} help={s.help}><Switch checked={v === 'true'} onChange={c => set(s.key, String(c))} label={s.label} /></Field>;
      case 'EMAIL':
        return <Field key={s.key} label={s.label} help={s.help}><input className="input" inputMode="email" value={v} onChange={e => set(s.key, e.target.value)} /></Field>;
      default:
        return <Field key={s.key} label={s.label} help={s.help}><input className="input" value={v} onChange={e => set(s.key, e.target.value)} />{hindiBox(s)}</Field>;
    }
  };

  const list = all.filter(s => s.groupName === tab).sort((a, b) => a.sortOrder - b.sortOrder);
  return (
    <>
      <PageHeader title="Website texts" sub="Headings, paragraphs, contact details and photos on every page. Changes go live when you press Save." />
      <Tabs items={GROUPS.map(g => [g, g])} value={tab} onChange={setTab} />
      <div className="card">
        <div className="bd" style={{ maxWidth: 860 }}>
          {NOTE[tab] && <div className="alert info">{NOTE[tab]}</div>}
          {list.map(renderField)}
        </div>
        <div className="savebar">
          {n > 0 && <span className="dirty">{n} unsaved change{n > 1 ? 's' : ''}</span>}
          {GROUP_PAGE[tab] && <a className="btn ghost" href={siteUrl(GROUP_PAGE[tab])} target="_blank" rel="noopener"><Ic name="ext" /> View page</a>}
          <button className="btn" disabled={!n} onClick={() => { setDirty({}); setDirtyHi({}); }}>Undo</button>
          <Btn className="pri" disabled={!n} onClick={save}>Save changes</Btn>
        </div>
      </div>
    </>
  );
}
