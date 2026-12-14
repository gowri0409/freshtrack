import { AlertTriangle, CheckCircle2, ChevronRight, Hourglass, Package, Plus } from 'lucide-react';
import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Cell, Pie, PieChart, ResponsiveContainer, Tooltip } from 'recharts';
import { errorText } from '../api/client';
import { dashboardApi } from '../api/endpoints';
import type { DashboardSummary, FoodItem } from '../api/types';
import Alert from '../components/Alert';
import StatCard from '../components/StatCard';
import StatusBadge, { daysLabel, STATUS_META } from '../components/StatusBadge';
import { useAuth } from '../context/AuthContext';

export default function DashboardPage() {
  const { user } = useAuth();
  const [data, setData] = useState<DashboardSummary | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    dashboardApi.summary().then(setData).catch((e) => setError(errorText(e)));
  }, []);

  if (error) return <Alert>{error}</Alert>;
  if (!data) return <p className="text-stone-500">Loading dashboard…</p>;

  const pie = [
    { name: STATUS_META.FRESH.label, value: data.freshCount, color: STATUS_META.FRESH.color },
    { name: STATUS_META.EXPIRING_SOON.label, value: data.expiringSoonCount, color: STATUS_META.EXPIRING_SOON.color },
    { name: STATUS_META.EXPIRED.label, value: data.expiredCount, color: STATUS_META.EXPIRED.color },
  ].filter((d) => d.value > 0);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="page-title">Hello, {user!.name.split(' ')[0]} 👋</h1>
          <p className="page-subtitle">
            Here's your kitchen today. Items within {data.expiryThresholdDays} day{data.expiryThresholdDays === 1 ? '' : 's'} of expiry count as expiring soon.
          </p>
        </div>
        <Link to="/inventory?add=1" className="btn-primary"><Plus size={18} /> Add food</Link>
      </div>

      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        <StatCard label="Total items" value={data.totalItems} hint={`${data.categoryCount} categories`} tone="plain" icon={Package} to="/inventory" />
        <StatCard label="Fresh" value={data.freshCount} hint="Good to eat" tone="green" icon={CheckCircle2} to="/inventory?status=FRESH" />
        <StatCard label="Expiring soon" value={data.expiringSoonCount} hint="Use these first" tone="orange" icon={Hourglass} to="/inventory?status=EXPIRING_SOON" />
        <StatCard label="Expired" value={data.expiredCount} hint="Check and discard" tone="red" icon={AlertTriangle} to="/inventory?status=EXPIRED" />
      </div>

      <div className="grid gap-6 lg:grid-cols-3">
        <div className="card p-5 lg:col-span-1">
          <h2 className="font-bold text-green-950">Inventory status</h2>
          {pie.length === 0 ? (
            <EmptyInventory />
          ) : (
            <>
              <div className="h-52">
                <ResponsiveContainer>
                  <PieChart>
                    <Pie data={pie} dataKey="value" nameKey="name" innerRadius={55} outerRadius={80} paddingAngle={2} stroke="none">
                      {pie.map((d) => <Cell key={d.name} fill={d.color} />)}
                    </Pie>
                    <Tooltip />
                  </PieChart>
                </ResponsiveContainer>
              </div>
              <ul className="space-y-1 text-sm">
                {pie.map((d) => (
                  <li key={d.name} className="flex items-center justify-between">
                    <span className="flex items-center gap-2">
                      <span className="h-2.5 w-2.5 rounded-full" style={{ background: d.color }} />
                      {d.name}
                    </span>
                    <span className="tabular-nums text-stone-600">
                      {d.value} ({Math.round((100 * d.value) / data.totalItems)}%)
                    </span>
                  </li>
                ))}
              </ul>
            </>
          )}
        </div>

        <ItemList
          className="lg:col-span-2"
          title="Use these first"
          tone="orange"
          emptyText="Nothing is expiring soon. 🎉"
          items={data.expiringSoon}
          link="/inventory?status=EXPIRING_SOON"
        />
      </div>

      {data.recentlyExpired.length > 0 && (
        <ItemList
          title="Expired: check and discard"
          tone="red"
          emptyText=""
          items={data.recentlyExpired}
          link="/inventory?status=EXPIRED"
        />
      )}
    </div>
  );
}

function ItemList({ title, items, emptyText, link, tone, className = '' }: {
  title: string; items: FoodItem[]; emptyText: string; link: string; tone: 'orange' | 'red'; className?: string;
}) {
  const head = tone === 'orange' ? 'bg-orange-500' : 'bg-red-600';
  const Icon = tone === 'orange' ? Hourglass : AlertTriangle;
  return (
    <div className={`card overflow-hidden ${className}`}>
      <div className={`flex items-center justify-between px-5 py-3 text-white ${head}`}>
        <h2 className="flex items-center gap-2 font-bold"><Icon size={18} /> {title}</h2>
        <Link to={link} className="flex items-center text-sm font-semibold text-white/90 hover:text-white">View all <ChevronRight size={16} /></Link>
      </div>
      <div className="px-5 py-2">
      {items.length === 0 ? (
        <p className="py-6 text-center text-sm text-stone-500">{emptyText}</p>
      ) : (
        <ul className="divide-y divide-stone-100">
          {items.map((f) => (
            <li key={f.id} className="flex items-center justify-between gap-3 py-2.5">
              <div className="min-w-0">
                <div className="truncate font-semibold">{f.name}</div>
                <div className="text-xs text-stone-500">{f.categoryName ?? 'Uncategorized'} · {daysLabel(f.daysRemaining)}</div>
              </div>
              <StatusBadge status={f.status} />
            </li>
          ))}
        </ul>
      )}
      </div>
    </div>
  );
}

function EmptyInventory() {
  return (
    <div className="py-10 text-center text-sm text-stone-500">
      Your inventory is empty.
      <div className="mt-3"><Link to="/inventory?add=1" className="btn-primary">Add your first item</Link></div>
    </div>
  );
}
