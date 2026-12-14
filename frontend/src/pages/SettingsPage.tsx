import { Bell, Mail } from 'lucide-react';
import { useEffect, useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { errorText } from '../api/client';
import { notificationApi, userApi } from '../api/endpoints';
import type { NotificationEntry, NotificationRunResult } from '../api/types';
import Alert from '../components/Alert';
import { useAuth } from '../context/AuthContext';

const REMINDER_OPTIONS = [
  { value: 0, label: 'Once only (no repeats)' },
  { value: 1, label: 'Every hour' },
  { value: 3, label: 'Every 3 hours' },
  { value: 6, label: 'Every 6 hours' },
  { value: 12, label: 'Every 12 hours' },
  { value: 24, label: 'Every day' },
];

export default function SettingsPage() {
  const { user, setUser } = useAuth();
  const [form, setForm] = useState({
    emailNotifications: user!.emailNotifications,
    expiryThresholdDays: user!.expiryThresholdDays,
    reminderIntervalHours: user!.reminderIntervalHours ?? 24,
  });
  const [msg, setMsg] = useState<{ kind: 'error' | 'success'; text: string } | null>(null);
  const [history, setHistory] = useState<NotificationEntry[]>([]);
  const [channels, setChannels] = useState<{ emailConfigured: boolean } | null>(null);
  const [run, setRun] = useState<NotificationRunResult | null>(null);
  const [checking, setChecking] = useState(false);

  const loadHistory = () => notificationApi.history().then(setHistory).catch(() => {});
  useEffect(() => {
    loadHistory();
    notificationApi.channels().then(setChannels).catch(() => {});
  }, []);

  const save = async (e: FormEvent) => {
    e.preventDefault();
    setMsg(null);
    try {
      const updated = await userApi.update({ ...form, name: user!.name, phone: user!.phone });
      setUser(updated);
      setMsg({ kind: 'success', text: 'Settings saved.' });
    } catch (err) {
      setMsg({ kind: 'error', text: errorText(err) });
    }
  };

  const checkNow = async () => {
    setChecking(true);
    setRun(null);
    try {
      setRun(await notificationApi.checkNow());
      loadHistory();
    } catch (err) {
      setMsg({ kind: 'error', text: errorText(err) });
    } finally {
      setChecking(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="page-title">Alerts</h1>
        <p className="page-subtitle">Choose how and when FreshTrack warns you about expiring food.</p>
      </div>

      <form onSubmit={save} className="card space-y-5 p-6">
        {msg && <Alert kind={msg.kind}>{msg.text}</Alert>}
        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label className="label" htmlFor="reminder">Remind me</label>
            <select id="reminder" className="input" value={form.reminderIntervalHours}
                    onChange={(e) => setForm({ ...form, reminderIntervalHours: Number(e.target.value) })}>
              {REMINDER_OPTIONS.map((o) => <option key={o.value} value={o.value}>{o.label}</option>)}
            </select>
            <p className="mt-1 text-xs text-stone-500">
              {form.reminderIntervalHours === 0
                ? 'You get one alert when an item is expiring soon and one when it expires.'
                : 'Alerts repeat until you mark the item Used or Wasted. No automatic alerts between 10 PM and 7 AM.'}
            </p>
          </div>
          <div>
            <label className="label" htmlFor="threshold">"Expiring soon" means within</label>
            <div className="flex items-center gap-2">
              <input id="threshold" type="number" min={1} max={30} className="input w-24" value={form.expiryThresholdDays}
                     onChange={(e) => setForm({ ...form, expiryThresholdDays: Number(e.target.value) })} />
              <span className="text-sm text-stone-600">days</span>
            </div>
          </div>
        </div>

        <fieldset className="space-y-3">
          <legend className="label">Alert channels</legend>
          <Toggle icon={Mail} label="Email alerts" description={`Sent to ${user!.email}`} checked={form.emailNotifications}
                  onChange={(v) => setForm({ ...form, emailNotifications: v })}
                  warning={channels && !channels.emailConfigured ? 'Email is not configured on the server yet.' : undefined} />
        </fieldset>
        <p className="text-xs text-stone-500">
          Your name and mobile number are edited on <Link to="/profile" className="font-semibold text-green-700 hover:underline">My profile</Link>.
        </p>

        <div className="flex justify-end">
          <button className="btn-primary">Save alert settings</button>
        </div>
      </form>

      <div className="card p-6">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="flex items-center gap-2 font-bold text-green-950"><Bell size={18} className="text-orange-500" /> Notification history</h2>
            <p className="text-sm text-stone-500">Checked automatically every hour. Use the button to check right away.</p>
          </div>
          <button className="btn-secondary" onClick={checkNow} disabled={checking}>{checking ? 'Checking…' : 'Check & send now'}</button>
        </div>
        {run && (
          <div className="mt-4">
            <Alert kind={run.alertsSent > 0 ? 'success' : 'info'}>
              {run.alertsSent > 0
                ? `Sent ${run.alertsSent} alert(s) via ${run.channelsUsed.join(' & ')}.`
                : 'No new alerts to send.'}
              {run.skipped.length > 0 && <ul className="mt-1 list-disc pl-5">{run.skipped.map((s) => <li key={s}>{s}</li>)}</ul>}
            </Alert>
          </div>
        )}
        <ul className="mt-4 divide-y divide-stone-100">
          {history.length === 0 && <li className="py-6 text-center text-sm text-stone-500">No alerts sent yet.</li>}
          {history.map((n) => (
            <li key={n.id} className="flex items-center justify-between py-2 text-sm">
              <span>
                <Mail size={15} className="mr-2 inline text-green-700" />
                <span className="font-medium">{n.foodItemName}</span>{' '}
                <span className={`ml-1 rounded-full px-2 py-0.5 text-xs font-bold text-white ${n.alertType === 'EXPIRED' ? 'bg-red-600' : 'bg-orange-500'}`}>
                  {n.alertType === 'EXPIRED' ? 'Expired' : 'Expiring soon'}
                </span>
                {n.timesSent > 1 && (
                  <span className="ml-2 rounded-full bg-stone-100 px-2 py-0.5 text-xs text-stone-600">sent {n.timesSent}×</span>
                )}
              </span>
              <span className="text-xs text-stone-500">{n.timesSent > 1 ? 'last ' : ''}{new Date(n.sentAt).toLocaleString()}</span>
            </li>
          ))}
        </ul>
      </div>
    </div>
  );
}

function Toggle({ icon: Icon, label, description, checked, onChange, warning }: {
  icon: typeof Mail; label: string; description: string; checked: boolean; onChange: (v: boolean) => void; warning?: string;
}) {
  return (
    <label className={`flex cursor-pointer items-start gap-3 rounded-xl border p-3.5 transition ${checked ? 'border-green-300 bg-green-50' : 'border-stone-200 hover:bg-stone-50'}`}>
      <input type="checkbox" className="mt-1 h-4 w-4 accent-green-600" checked={checked} onChange={(e) => onChange(e.target.checked)} />
      <span>
        <span className="flex items-center gap-1.5 text-sm font-semibold"><Icon size={15} className="text-green-700" />{label}</span>
        <span className="block text-xs text-stone-500">{description}</span>
        {warning && checked && <span className="mt-1 block text-xs text-orange-700">⚠ {warning}</span>}
      </span>
    </label>
  );
}
