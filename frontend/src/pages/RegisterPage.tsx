import { useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { errorText } from '../api/client';
import Alert from '../components/Alert';
import GoogleSignInButton from '../components/GoogleSignInButton';
import PasswordInput from '../components/PasswordInput';
import { useAuth } from '../context/AuthContext';
import AuthShell from './AuthShell';

export default function RegisterPage() {
  const { register } = useAuth();
  const [form, setForm] = useState({ name: '', email: '', password: '', phone: '' });
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const set = (k: keyof typeof form) => (e: React.ChangeEvent<HTMLInputElement>) => setForm({ ...form, [k]: e.target.value });

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await register({ ...form, phone: form.phone.trim() || undefined });
    } catch (err) {
      setError(errorText(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <AuthShell title="Create your account" subtitle="Start tracking expiry dates and waste less food.">
      <form onSubmit={submit} className="space-y-4">
        {error && <Alert>{error}</Alert>}
        <div>
          <label className="label" htmlFor="name">Name</label>
          <input id="name" required className="input" value={form.name} onChange={set('name')} autoComplete="name" />
        </div>
        <div>
          <label className="label" htmlFor="email">Email</label>
          <input id="email" type="email" required className="input" value={form.email} onChange={set('email')} autoComplete="email" />
        </div>
        <div>
          <label className="label" htmlFor="password">Password</label>
          <PasswordInput id="password" required minLength={8} value={form.password} onChange={set('password')} autoComplete="new-password" />
          <p className="mt-1 text-xs text-stone-500">At least 8 characters.</p>
        </div>
        <div>
          <label className="label" htmlFor="phone">Mobile number <span className="font-normal text-stone-400">(optional)</span></label>
          <input id="phone" type="tel" className="input" placeholder="+91 98765 43210" value={form.phone} onChange={set('phone')} autoComplete="tel" />
        </div>
        <button className="btn-primary w-full py-3" disabled={busy}>{busy ? 'Creating account…' : 'Create account'}</button>
      </form>
      <GoogleSignInButton onError={setError} text="signup_with" />
      <p className="mt-6 text-center text-sm text-stone-500">
        Already registered? <Link to="/login" className="font-semibold text-orange-600 hover:underline">Log in</Link>
      </p>
    </AuthShell>
  );
}
