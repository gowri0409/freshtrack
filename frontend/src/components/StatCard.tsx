import type { LucideIcon } from 'lucide-react';
import { Link } from 'react-router-dom';

const TONES = {
  green: { card: 'from-green-500 to-green-700 text-white', icon: 'bg-white/20 text-white', hint: 'text-green-50/90' },
  orange: { card: 'from-orange-400 to-orange-600 text-white', icon: 'bg-white/20 text-white', hint: 'text-orange-50/90' },
  red: { card: 'from-red-500 to-red-700 text-white', icon: 'bg-white/20 text-white', hint: 'text-red-50/90' },
  plain: { card: 'from-white to-white text-green-950 border border-stone-200/70', icon: 'bg-green-50 text-green-700', hint: 'text-stone-500' },
} as const;

interface Props {
  label: string;
  value: number | string;
  hint?: string;
  tone: keyof typeof TONES;
  icon: LucideIcon;
  to?: string;
}

export default function StatCard({ label, value, hint, tone, icon: Icon, to }: Props) {
  const t = TONES[tone];
  const body = (
    <div className={`relative overflow-hidden rounded-2xl bg-gradient-to-br p-5 shadow-soft transition ${t.card} ${to ? 'hover:-translate-y-0.5 hover:shadow-lg' : ''}`}>
      <div className="flex items-start justify-between gap-3">
        <div>
          <div className="text-sm font-semibold opacity-90">{label}</div>
          <div className="mt-1 text-4xl font-extrabold tabular-nums">{value}</div>
        </div>
        <span className={`rounded-xl p-2.5 ${t.icon}`}>
          <Icon size={22} />
        </span>
      </div>
      {hint && <div className={`mt-2 text-xs font-medium ${t.hint}`}>{hint}</div>}
    </div>
  );
  return to ? <Link to={to}>{body}</Link> : body;
}
