import { AlertTriangle, CheckCircle2, Hourglass, type LucideIcon } from 'lucide-react';
import type { ExpiryStatus } from '../api/types';

/** One place for the status colours: green = fresh, orange = expiring soon, red = expired. */
export const STATUS_META: Record<
  ExpiryStatus,
  { label: string; color: string; icon: LucideIcon; badge: string; row: string; bar: string; soft: string; text: string; ring: string }
> = {
  FRESH: {
    label: 'Fresh',
    color: '#16a34a',
    icon: CheckCircle2,
    badge: 'bg-green-600 text-white',
    row: 'bg-white',
    bar: 'shadow-[inset_5px_0_0_#22c55e]',
    soft: 'bg-green-50',
    text: 'text-green-700',
    ring: 'ring-green-600',
  },
  EXPIRING_SOON: {
    label: 'Expiring Soon',
    color: '#f97316',
    icon: Hourglass,
    badge: 'bg-orange-500 text-white',
    row: 'bg-orange-50/60',
    bar: 'shadow-[inset_5px_0_0_#f97316]',
    soft: 'bg-orange-50',
    text: 'text-orange-700',
    ring: 'ring-orange-500',
  },
  EXPIRED: {
    label: 'Expired',
    color: '#dc2626',
    icon: AlertTriangle,
    badge: 'bg-red-600 text-white',
    row: 'bg-red-50/70',
    bar: 'shadow-[inset_5px_0_0_#dc2626]',
    soft: 'bg-red-50',
    text: 'text-red-700',
    ring: 'ring-red-600',
  },
};

export default function StatusBadge({ status }: { status: ExpiryStatus }) {
  const meta = STATUS_META[status];
  const Icon = meta.icon;
  return (
    <span
      className={`inline-flex items-center gap-1 whitespace-nowrap rounded-full px-2.5 py-1 text-xs font-bold uppercase tracking-wide shadow-sm ${meta.badge} ${
        status === 'EXPIRED' ? 'animate-pulse' : ''
      }`}
    >
      <Icon size={13} strokeWidth={2.5} />
      {meta.label}
    </span>
  );
}

export function daysLabel(days: number): string {
  if (days < 0) return `Expired ${-days} day${days === -1 ? '' : 's'} ago`;
  if (days === 0) return 'Expires today';
  if (days === 1) return 'Expires tomorrow';
  return `${days} days left`;
}

export function formatDate(iso: string | null): string {
  if (!iso) return '—';
  const [y, m, d] = iso.split('-').map(Number);
  return new Date(y, m - 1, d).toLocaleDateString(undefined, { day: 'numeric', month: 'short', year: 'numeric' });
}
