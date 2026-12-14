import { KeyRound, LogOut, Mail, Phone, Save, ShieldAlert, Trash2, User } from 'lucide-react';
import { useState, type FormEvent } from 'react';
import { errorText } from '../api/client';
import { userApi } from '../api/endpoints';
import Alert from '../components/Alert';
import Modal from '../components/Modal';
import PasswordInput from '../components/PasswordInput';
import { useAuth } from '../context/AuthContext';

type Msg = { kind: 'error' | 'success'; text: string } | null;

export default function ProfilePage() {
  const { user, setUser, logout, deleteAccount } = useAuth();
  const u = user!;
  const initials = u.name.split(/\s+/).filter(Boolean).slice(0, 2).map((p) => p[0]!.toUpperCase()).join('');

  // --- personal details ---
  const [details, setDetails] = useState({ name: u.name, phone: u.phone ?? '' });
  const [detailsMsg, setDetailsMsg] = useState<Msg>(null);
  const saveDetails = async (e: FormEvent) => {
    e.preventDefault();
    setDetailsMsg(null);
    try {
      const updated = await userApi.update({
        name: details.name,
        phone: details.phone.trim() || null,
        emailNotifications: u.emailNotifications,
        expiryThresholdDays: u.expiryThresholdDays,
        reminderIntervalHours: u.reminderIntervalHours,
      });
      setUser(updated);
      setDetails({ name: updated.name, phone: updated.phone ?? '' });
      setDetailsMsg({ kind: 'success', text: 'Profile updated.' });
    } catch (err) {
      setDetailsMsg({ kind: 'error', text: errorText(err) });
    }
  };

  // --- password ---
  const [pw, setPw] = useState({ current: '', next: '', confirm: '' });
  const [pwMsg, setPwMsg] = useState<Msg>(null);
  const savePassword = async (e: FormEvent) => {
    e.preventDefault();
    setPwMsg(null);
    if (pw.next !== pw.confirm) {
      setPwMsg({ kind: 'error', text: 'The new passwords do not match.' });
      return;
    }
    try {
      await userApi.changePassword(u.hasPassword ? pw.current : null, pw.next);
      setUser({ ...u, hasPassword: true });
      setPw({ current: '', next: '', confirm: '' });
      setPwMsg({ kind: 'success', text: u.hasPassword ? 'Password changed.' : 'Password set. You can now also log in with your email and password.' });
    } catch (err) {
      setPwMsg({ kind: 'error', text: errorText(err) });
    }
  };

  // --- delete account ---
  const [confirmOpen, setConfirmOpen] = useState(false);
  const [confirmText, setConfirmText] = useState('');
  const [deleting, setDeleting] = useState(false);
  const [deleteError, setDeleteError] = useState<string | null>(null);
  const doDelete = async () => {
    setDeleting(true);
    setDeleteError(null);
    try {
      await deleteAccount();
    } catch (err) {
      setDeleteError(errorText(err));
      setDeleting(false);
    }
  };

  return (
    <div className="space-y-6">
      {/* Header card */}
      <div className="relative overflow-hidden rounded-2xl bg-gradient-to-r from-green-700 to-green-900 p-6 text-white shadow-soft">
        <div className="absolute -right-10 -top-10 h-40 w-40 rounded-full bg-orange-400/30 blur-2xl" />
        <div className="relative flex flex-wrap items-center gap-4">
          <span className="flex h-16 w-16 items-center justify-center rounded-full bg-orange-500 text-2xl font-extrabold ring-4 ring-white/30">
            {initials || '?'}
          </span>
          <div className="min-w-0 flex-1">
            <h1 className="truncate text-2xl font-extrabold">{u.name}</h1>
            <p className="flex items-center gap-1.5 truncate text-sm text-green-100"><Mail size={14} /> {u.email}</p>
          </div>
          <button className="btn border border-white/30 bg-white/10 text-white hover:bg-white/20" onClick={logout}>
            <LogOut size={18} /> Log out
          </button>
        </div>
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        {/* Personal details */}
        <form onSubmit={saveDetails} className="card space-y-4 p-6">
          <SectionTitle icon={User} title="Personal details" subtitle="Your name and contact number." />
          {detailsMsg && <Alert kind={detailsMsg.kind}>{detailsMsg.text}</Alert>}
          <div>
            <label className="label" htmlFor="name">Full name</label>
            <input id="name" className="input" required maxLength={100} value={details.name} onChange={(e) => setDetails({ ...details, name: e.target.value })} />
          </div>
          <div>
            <label className="label" htmlFor="email">Email</label>
            <input id="email" className="input bg-stone-50 text-stone-500" value={u.email} disabled />
            <p className="mt-1 text-xs text-stone-500">Your email is your login, so it can't be changed.</p>
          </div>
          <div>
            <label className="label" htmlFor="phone"><Phone size={14} className="mr-1 inline" />Mobile number</label>
            <input id="phone" type="tel" className="input" placeholder="+91 98765 43210" value={details.phone} onChange={(e) => setDetails({ ...details, phone: e.target.value })} />
          </div>
          <div className="flex justify-end">
            <button className="btn-primary"><Save size={18} /> Save changes</button>
          </div>
        </form>

        {/* Password */}
        <form onSubmit={savePassword} className="card space-y-4 p-6">
          <SectionTitle
            icon={KeyRound}
            title={u.hasPassword ? 'Change password' : 'Set a password'}
            subtitle={u.hasPassword ? 'Use at least 8 characters.' : 'You signed up with Google. Add a password to also log in with your email.'}
          />
          {pwMsg && <Alert kind={pwMsg.kind}>{pwMsg.text}</Alert>}
          {u.hasPassword && (
            <div>
              <label className="label" htmlFor="current">Current password</label>
              <PasswordInput id="current" required value={pw.current} onChange={(e) => setPw({ ...pw, current: e.target.value })} autoComplete="current-password" />
            </div>
          )}
          <div>
            <label className="label" htmlFor="new">New password</label>
            <PasswordInput id="new" required minLength={8} value={pw.next} onChange={(e) => setPw({ ...pw, next: e.target.value })} autoComplete="new-password" />
          </div>
          <div>
            <label className="label" htmlFor="confirm">Confirm new password</label>
            <PasswordInput id="confirm" required minLength={8} value={pw.confirm} onChange={(e) => setPw({ ...pw, confirm: e.target.value })} autoComplete="new-password" />
          </div>
          <div className="flex justify-end">
            <button className="btn-primary"><KeyRound size={18} /> {u.hasPassword ? 'Change password' : 'Set password'}</button>
          </div>
        </form>
      </div>

      {/* Danger zone */}
      <div className="rounded-2xl border-2 border-red-200 bg-red-50/60 p-6">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <SectionTitle
            icon={ShieldAlert}
            tone="red"
            title="Delete account"
            subtitle="Permanently removes your account, all food items, categories and alert history. This cannot be undone."
          />
          <button className="btn-danger" onClick={() => { setConfirmOpen(true); setConfirmText(''); setDeleteError(null); }}>
            <Trash2 size={18} /> Delete my account
          </button>
        </div>
      </div>

      {confirmOpen && (
        <Modal title="Delete your account?" onClose={() => !deleting && setConfirmOpen(false)}>
          <div className="space-y-4">
            <p className="text-sm text-stone-600">
              Everything for <strong>{u.email}</strong> will be deleted forever. Type <strong className="text-red-600">DELETE</strong> to confirm.
            </p>
            {deleteError && <Alert>{deleteError}</Alert>}
            <input className="input" autoFocus value={confirmText} onChange={(e) => setConfirmText(e.target.value)} placeholder="DELETE" />
            <div className="flex justify-end gap-2">
              <button className="btn-secondary" onClick={() => setConfirmOpen(false)} disabled={deleting}>Cancel</button>
              <button className="btn-danger" onClick={doDelete} disabled={confirmText !== 'DELETE' || deleting}>
                <Trash2 size={18} /> {deleting ? 'Deleting…' : 'Delete forever'}
              </button>
            </div>
          </div>
        </Modal>
      )}
    </div>
  );
}

function SectionTitle({ icon: Icon, title, subtitle, tone = 'green' }: {
  icon: typeof User; title: string; subtitle: string; tone?: 'green' | 'red';
}) {
  return (
    <div className="flex items-start gap-3">
      <span className={`rounded-xl p-2.5 ${tone === 'red' ? 'bg-red-100 text-red-600' : 'bg-green-100 text-green-700'}`}>
        <Icon size={20} />
      </span>
      <div>
        <h2 className={`font-bold ${tone === 'red' ? 'text-red-700' : 'text-green-950'}`}>{title}</h2>
        <p className="text-sm text-stone-500">{subtitle}</p>
      </div>
    </div>
  );
}
