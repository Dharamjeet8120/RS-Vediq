/** Admin users, activity log, my account (password + 2-step login) and backup. */
import { useCallback, useEffect, useRef, useState } from 'react';
import { useAdmin, PageHeader, Empty, Modal, Field, Btn, Switch, Pager, Loading, fmtDate, ago, todayIso, downloadResponse, useFormErrors } from '../ui';
import { Ic } from '../icons';

// ---------------------------------------------------------------- admin users
export function Users() {
  const { api, toast, fail, confirm, me } = useAdmin();
  const [users, setUsers] = useState(null);
  const [editing, setEditing] = useState(undefined);
  const load = useCallback(() => api('GET', '/api/admin/users').then(setUsers, fail), [api, fail]);
  useEffect(() => { load(); }, [load]);
  const del = async u => {
    if (!(await confirm(<>Delete the admin <b>{u.email}</b>? They will no longer be able to log in.</>, { danger: true, ok: 'Delete' }))) return;
    try { await api('DELETE', '/api/admin/users/' + u.id); toast('Admin deleted'); load(); } catch (e) { fail(e); }
  };
  return (
    <>
      <PageHeader title="Admin users" sub="People who can log in to this panel. Main admins can also manage admin users."
        actions={<button className="btn pri" onClick={() => setEditing(null)}><Ic name="plus" /> Add admin</button>} />
      <div className="card"><div className="tbl-wrap">
        {!users ? <Loading /> : (
          <table className="tbl">
            <thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Status</th><th>Last login</th><th className="w1" /></tr></thead>
            <tbody>
              {users.map(u => (
                <tr key={u.id}>
                  <td><b>{u.name}</b>{u.id === me.id && <> <span className="badge b-blue">You</span></>}</td>
                  <td>{u.email}</td>
                  <td>{u.role === 'SUPER_ADMIN' ? <span className="badge b-gold">Main admin</span> : <span className="badge b-blue">Editor</span>}</td>
                  <td>{u.active ? <span className="badge b-on">Active</span> : <span className="badge b-off">Switched off</span>}{u.twoFactor && <> <span className="badge b-blue">2-step</span></>}</td>
                  <td className="small muted">{u.lastLoginAt ? ago(u.lastLoginAt) : 'Never'}</td>
                  <td className="nowrap">
                    <button className="btn icon ghost" title="Edit" onClick={() => setEditing(u)}><Ic name="edit" /></button>
                    {u.id !== me.id && <button className="btn icon ghost danger" title="Delete" onClick={() => del(u)}><Ic name="trash" /></button>}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div></div>
      {editing !== undefined && <UserForm user={editing} onClose={() => setEditing(undefined)} onSaved={load} />}
    </>
  );
}

function UserForm({ user, onClose, onSaved }) {
  const { api, toast } = useAdmin();
  const isNew = !user;
  const [f, setF] = useState({ name: user?.name || '', email: user?.email || '', password: '', role: user?.role || 'EDITOR', active: user ? user.active : true });
  const [errors, showErrors] = useFormErrors();
  const set = k => e => setF({ ...f, [k]: e.target.value });
  const save = async () => {
    try {
      await api(isNew ? 'POST' : 'PUT', isNew ? '/api/admin/users' : '/api/admin/users/' + user.id, { ...f, name: f.name.trim(), email: f.email.trim(), password: f.password || null });
      toast('Saved');
      onClose();
      onSaved();
    } catch (e) { showErrors(e); }
  };
  return (
    <Modal title={isNew ? 'Add admin' : 'Edit admin'} onClose={onClose} footer={<><button className="btn" onClick={onClose}>Cancel</button><Btn className="pri" onClick={save}>Save</Btn></>}>
      <form autoComplete="off" onSubmit={e => e.preventDefault()}>
        <Field label="Name *" error={errors.name}><input className="input" maxLength={100} value={f.name} onChange={set('name')} /></Field>
        <Field label="Email *" error={errors.email}><input className="input" type="email" maxLength={150} value={f.email} onChange={set('email')} /></Field>
        <Field label={isNew ? 'Password *' : 'New password'} error={errors.password}
          help={isNew ? 'At least 8 characters with letters and numbers.' : 'Leave empty to keep the current password. Setting one logs them out everywhere and switches off their 2-step login.'}>
          <input className="input" type="password" autoComplete="new-password" maxLength={72} value={f.password} onChange={set('password')} />
        </Field>
        <Field label="Role">
          <select className="input" value={f.role} onChange={set('role')}>
            <option value="EDITOR">Editor — website, products, enquiries</option>
            <option value="SUPER_ADMIN">Main admin — everything incl. admin users</option>
          </select>
        </Field>
        <div className="field"><Switch checked={f.active} onChange={v => setF({ ...f, active: v })} label="Can log in" /></div>
      </form>
    </Modal>
  );
}

// ---------------------------------------------------------------- activity log
export function Activity() {
  const { api, fail } = useAdmin();
  const [page, setPage] = useState(0);
  const [d, setD] = useState(null);
  useEffect(() => { api('GET', `/api/admin/activity?page=${page}&size=50`).then(setD, fail); }, [api, fail, page]);
  return (
    <>
      <PageHeader title="Activity log" sub="Every change made in the admin panel, newest first." />
      <div className="card">
        <div className="tbl-wrap">
          {!d ? <Loading /> : d.content.length ? (
            <table className="tbl">
              <thead><tr><th>When</th><th>Who</th><th>Action</th><th>What</th><th>Details</th></tr></thead>
              <tbody>
                {d.content.map(a => (
                  <tr key={a.id}><td className="nowrap small">{fmtDate(a.createdAt)}</td><td className="small">{a.adminEmail}</td><td><span className="tag">{a.action}</span></td><td>{a.entityType}</td><td className="small muted">{a.details}</td></tr>
                ))}
              </tbody>
            </table>
          ) : <Empty icon="clock">No activity yet.</Empty>}
        </div>
        <Pager data={d} onPage={setPage} />
      </div>
    </>
  );
}

// ---------------------------------------------------------------- my account
const loadScript = src => new Promise((ok, no) => {
  if ([...document.scripts].some(x => x.src === src)) return window.QRCode ? ok() : setTimeout(ok, 300);
  const t = document.createElement('script');
  t.src = src;
  t.onload = ok;
  t.onerror = no;
  document.head.append(t);
});

export function Account() {
  const { api, toast, me, setMe, updateToken } = useAdmin();
  const [name, setName] = useState(me.name || '');
  const [pw, setPw] = useState({ currentPassword: '', newPassword: '', repeat: '' });
  const [pErr, showPErr] = useFormErrors();
  const [wErr, showWErr, setWErr] = useFormErrors();

  const saveName = async () => {
    try { setMe(await api('PUT', '/api/auth/me', { name: name.trim() })); toast('Profile saved'); } catch (e) { showPErr(e); }
  };
  const changePw = async () => {
    if (pw.newPassword !== pw.repeat) return setWErr({ repeat: 'The two new passwords are not the same' });
    try {
      const r = await api('POST', '/api/auth/change-password', { currentPassword: pw.currentPassword, newPassword: pw.newPassword });
      updateToken(r.token);
      setPw({ currentPassword: '', newPassword: '', repeat: '' });
      setWErr({});
      toast('Password changed');
    } catch (e) { showWErr(e); }
  };
  const setP = k => e => setPw({ ...pw, [k]: e.target.value });
  return (
    <>
      <PageHeader title="My account" sub={me.email + ' · ' + (me.role === 'SUPER_ADMIN' ? 'Main admin' : 'Editor')} />
      <div className="grid2" style={{ gap: 16, alignItems: 'start' }}>
        <div className="card">
          <div className="hd"><h2>Profile</h2></div>
          <form className="bd" onSubmit={e => e.preventDefault()}>
            <Field label="Your name" error={pErr.name}><input className="input" maxLength={100} value={name} onChange={e => setName(e.target.value)} /></Field>
            <Btn type="submit" className="pri" onClick={saveName}>Save</Btn>
          </form>
        </div>
        <div className="card">
          <div className="hd"><h2>Change password</h2></div>
          <form className="bd" autoComplete="off" onSubmit={e => e.preventDefault()}>
            <Field label="Current password" error={wErr.currentPassword}><input className="input" type="password" autoComplete="current-password" value={pw.currentPassword} onChange={setP('currentPassword')} /></Field>
            <Field label="New password" help="At least 8 characters with letters and numbers." error={wErr.newPassword}><input className="input" type="password" autoComplete="new-password" maxLength={72} value={pw.newPassword} onChange={setP('newPassword')} /></Field>
            <Field label="Repeat new password" error={wErr.repeat}><input className="input" type="password" autoComplete="new-password" value={pw.repeat} onChange={setP('repeat')} /></Field>
            <Btn type="submit" className="pri" onClick={changePw}>Change password</Btn>
            <p className="small faint" style={{ marginBottom: 0 }}>You stay logged in here; other devices are logged out.</p>
          </form>
        </div>
        <TwoStep />
      </div>
    </>
  );
}

function TwoStep() {
  const { api, toast, fail, me, setMe } = useAdmin();
  const [setup, setSetup] = useState(null);
  const [code, setCode] = useState('');
  const [qrFailed, setQrFailed] = useState(false);
  const qrBox = useRef(null);

  useEffect(() => {
    if (!setup) return;
    setQrFailed(false);
    // The QR code is drawn in this browser — the secret never leaves the page
    loadScript('https://cdnjs.cloudflare.com/ajax/libs/qrcodejs/1.0.0/qrcode.min.js')
      .then(() => {
        if (!qrBox.current || !window.QRCode) throw new Error('no QR');
        qrBox.current.innerHTML = '';
        new window.QRCode(qrBox.current, { text: setup.uri, width: 180, height: 180, correctLevel: window.QRCode.CorrectLevel.M });
      })
      .catch(() => setQrFailed(true));
  }, [setup]);

  const start = async () => { try { setSetup(await api('POST', '/api/auth/2fa/setup')); setCode(''); } catch (e) { fail(e); } };
  const enable = async () => {
    try { setMe(await api('POST', '/api/auth/2fa/enable', { code: code.trim() })); setSetup(null); setCode(''); toast('2-step login is on'); } catch (e) { fail(e); }
  };
  const disable = async () => {
    try { setMe(await api('POST', '/api/auth/2fa/disable', { code: code.trim() })); setCode(''); toast('2-step login switched off'); } catch (e) { fail(e); }
  };
  const codeInput = style => (
    <input className="input" inputMode="numeric" maxLength={6} autoComplete="one-time-code" value={code} onChange={e => setCode(e.target.value.replace(/\D/g, '').slice(0, 6))} style={style} />
  );

  return (
    <div className="card">
      <div className="hd"><h2><Ic name="shield" /> 2-step login</h2>{me.twoFactor ? <span className="badge b-on">On</span> : <span className="badge b-off">Off</span>}</div>
      <div className="bd">
        {me.twoFactor ? (
          <form onSubmit={e => e.preventDefault()}>
            <p className="muted" style={{ marginTop: 0 }}>Logging in needs your password <b>and</b> a code from the authenticator app on your phone.</p>
            <Field label="Code from the app, to switch it off">{codeInput({ maxWidth: 180 })}</Field>
            <Btn type="submit" className="danger" onClick={disable}>Switch off 2-step login</Btn>
          </form>
        ) : !setup ? (
          <>
            <p className="muted" style={{ marginTop: 0 }}>Protect the admin panel even if someone learns your password. You need an authenticator app on your phone — Google Authenticator, Microsoft Authenticator or Authy (free).</p>
            <Btn className="pri" onClick={start}><Ic name="shield" /> Set up 2-step login</Btn>
          </>
        ) : (
          <>
            <ol className="steps">
              <li>Open the authenticator app and tap <b>+</b> → <b>Scan a QR code</b>.</li>
              <li>Scan this code:
                <div className="qr" ref={qrBox}><span className="small faint">{qrFailed ? 'QR could not load — use the setup key below.' : 'Loading QR…'}</span></div>
                <div className="small muted">Can't scan? Choose “Enter a setup key” and type: <code className="secret">{setup.secret.replace(/(.{4})/g, '$1 ').trim()}</code></div>
              </li>
              <li>Enter the 6-digit code the app shows:</li>
            </ol>
            <form onSubmit={e => e.preventDefault()}>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                {codeInput({ maxWidth: 160, fontSize: 18, letterSpacing: '.3em' })}
                <Btn type="submit" className="pri" onClick={enable}>Switch on</Btn>
                <button type="button" className="btn ghost" onClick={() => setSetup(null)}>Cancel</button>
              </div>
            </form>
          </>
        )}
      </div>
    </div>
  );
}

// ---------------------------------------------------------------- backup & restore
export function Backup() {
  const { api, toast, fail, confirm, me } = useAdmin();
  const [full, setFull] = useState(false);
  const sup = me.role === 'SUPER_ADMIN';
  const download = async () => {
    try {
      const res = await api('GET', '/api/admin/backup?full=' + full, undefined, { raw: true });
      await downloadResponse(res, `rsvediq-backup-${todayIso()}.json`);
      toast('Backup downloaded');
    } catch (e) { fail(e); }
  };
  const restore = async e => {
    const file = e.target.files[0];
    e.target.value = '';
    if (!file) return;
    let data;
    try { data = JSON.parse(await file.text()); } catch { return toast('This file is not a valid backup', 'err'); }
    if (data.app !== 'rsvediq') return toast('This is not an RS Vediq backup file', 'err');
    const when = String(data.exportedAt || '').slice(0, 16).replace('T', ' ');
    if (!(await confirm(<>Restore the backup from <b>{when}</b>? The current website content will be replaced.</>, { danger: true, ok: 'Restore' }))) return;
    try {
      const r = await api('POST', '/api/admin/backup/restore', data);
      toast('Restored: ' + Object.entries(r.restored).map(([k, v]) => `${v} ${k}`).join(', '));
    } catch (err) { fail(err); }
  };
  return (
    <>
      <PageHeader title="Backup & restore" sub="Keep a copy of your whole website on your computer. Download one every month, and before big changes." />
      <div className="grid2" style={{ gap: 16, alignItems: 'start' }}>
        <div className="card">
          <div className="hd"><h2><Ic name="download" /> Download backup</h2></div>
          <div className="bd">
            <p className="muted" style={{ marginTop: 0 }}>Website texts, page sections, filters, products, designs and articles — one .json file.</p>
            <label className="check" style={{ marginBottom: 14 }}><input type="checkbox" checked={full} onChange={e => setFull(e.target.checked)} /> Also include buyers, enquiries, quotations and orders</label>
            <Btn className="pri" onClick={download}><Ic name="download" /> Download backup</Btn>
            <p className="small faint">Photos stay safe in the image library (database); the backup keeps their links.</p>
          </div>
        </div>
        <div className="card">
          <div className="hd"><h2><Ic name="upload" /> Restore from backup</h2></div>
          <div className="bd">
            {sup ? (
              <>
                <div className="alert warn">Restoring replaces the current website texts, sections, products, designs and articles with the ones in the file. Buyers, enquiries, quotations and orders are never changed.</div>
                <label className="btn"><Ic name="upload" /> Choose backup file<input type="file" accept=".json,application/json" hidden onChange={restore} /></label>
              </>
            ) : <p className="muted">Only the main admin can restore a backup.</p>}
          </div>
        </div>
      </div>
    </>
  );
}
