import { AlertTriangle, CheckCircle2, Hourglass } from 'lucide-react';
import type { ReactNode } from 'react';

/** Two-column sign-in screen: brand panel on the left (large screens), form card on the right. */
export default function AuthShell({ title, subtitle, children }: { title: string; subtitle: string; children: ReactNode }) {
  return (
    <div className="flex min-h-screen bg-cream">
      <aside className="relative hidden w-[44%] flex-col justify-between overflow-hidden bg-gradient-to-br from-green-700 via-green-800 to-green-950 p-12 text-white lg:flex">
        <div className="absolute -right-24 -top-24 h-80 w-80 rounded-full bg-green-500/30 blur-3xl" />
        <div className="absolute -bottom-32 -left-16 h-96 w-96 rounded-full bg-orange-500/20 blur-3xl" />
        <div className="relative flex items-center gap-3">
          <img src="/logo.png" alt="" className="h-14 w-14 rounded-2xl bg-white shadow-lg" />
          <div>
            <div className="text-2xl font-extrabold tracking-tight">FreshTrack</div>
            <div className="text-sm text-green-100/80">Smart Food Expiry &amp; Monitoring System</div>
          </div>
        </div>
        <div className="relative">
          <h2 className="text-4xl font-extrabold leading-tight">
            Track Freshness.<br />
            <span className="text-orange-300">Reduce Waste.</span>
          </h2>
          <p className="mt-4 max-w-sm text-green-100/90">
            Know what's in your kitchen, get email reminders before food goes bad, and see how much you save.
          </p>
          <ul className="mt-8 space-y-3 text-sm font-semibold">
            <li className="flex items-center gap-3"><span className="rounded-lg bg-green-500 p-1.5"><CheckCircle2 size={16} /></span> Fresh: enjoy it</li>
            <li className="flex items-center gap-3"><span className="rounded-lg bg-orange-500 p-1.5"><Hourglass size={16} /></span> Expiring soon: use it first</li>
            <li className="flex items-center gap-3"><span className="rounded-lg bg-red-600 p-1.5"><AlertTriangle size={16} /></span> Expired: check and discard</li>
          </ul>
        </div>
        <p className="relative text-xs text-green-100/60">© {new Date().getFullYear()} FreshTrack</p>
      </aside>

      <main className="flex flex-1 items-center justify-center p-4 sm:p-8">
        <div className="w-full max-w-md">
          <div className="mb-6 text-center lg:text-left">
            <img src="/logo.png" alt="FreshTrack" className="mx-auto mb-4 h-16 w-16 rounded-2xl shadow-soft lg:hidden" />
            <h1 className="text-3xl font-extrabold tracking-tight text-green-950">{title}</h1>
            <p className="mt-1.5 text-sm text-stone-500">{subtitle}</p>
          </div>
          <div className="card p-6 sm:p-8">{children}</div>
        </div>
      </main>
    </div>
  );
}
