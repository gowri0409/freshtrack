import { CheckCircle2, Package, Percent, Trash2 } from 'lucide-react';
import { useEffect, useState } from 'react';
import {
  Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis,
} from 'recharts';
import { errorText } from '../api/client';
import { reportApi } from '../api/endpoints';
import type { Report } from '../api/types';
import Alert from '../components/Alert';
import StatCard from '../components/StatCard';
import { daysLabel, formatDate, STATUS_META } from '../components/StatusBadge';

function monthLabel(ym: string) {
  const [y, m] = ym.split('-').map(Number);
  return new Date(y, m - 1, 1).toLocaleDateString(undefined, { month: 'short', year: '2-digit' });
}

export default function ReportsPage() {
  const [months, setMonths] = useState(6);
  const [report, setReport] = useState<Report | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    reportApi.get(months).then(setReport).catch((e) => setError(errorText(e)));
  }, [months]);

  if (error) return <Alert>{error}</Alert>;
  if (!report) return <p className="text-stone-500">Loading reports…</p>;

  const { stats } = report;
  const trend = report.wastageTrend.map((t) => ({ ...t, label: monthLabel(t.month) }));

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="page-title">Reports & analytics</h1>
          <p className="page-subtitle">How your food gets used — and where it gets wasted.</p>
        </div>
        <select className="input w-auto" value={months} onChange={(e) => setMonths(Number(e.target.value))}>
          <option value={3}>Last 3 months</option>
          <option value={6}>Last 6 months</option>
          <option value={12}>Last 12 months</option>
        </select>
      </div>

      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        <StatCard label="Items tracked" value={stats.totalTracked} hint={`${stats.active} in stock now`} tone="plain" icon={Package} />
        <StatCard label="Consumed" value={stats.consumed} hint="Eaten before going bad" tone="green" icon={CheckCircle2} />
        <StatCard label="Wasted" value={stats.wasted} hint={`${stats.expiredActive} expired still in stock`} tone="red" icon={Trash2} />
        <StatCard label="Waste rate" value={stats.wasteRatePercent == null ? '—' : `${stats.wasteRatePercent}%`}
                  hint="wasted ÷ (consumed + wasted)" tone="orange" icon={Percent} />
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <div className="card p-5">
          <h2 className="mb-4 font-bold text-green-950">Wastage trend</h2>
          <div className="h-72">
            <ResponsiveContainer>
              <BarChart data={trend} margin={{ left: -20, right: 10 }} barGap={2}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e7e5e4" vertical={false} />
                <XAxis dataKey="label" fontSize={12} />
                <YAxis allowDecimals={false} fontSize={12} />
                <Tooltip cursor={{ fill: '#f5f5f4' }} />
                <Legend />
                <Bar dataKey="consumed" name="Consumed" fill={STATUS_META.FRESH.color} radius={[3, 3, 0, 0]} />
                <Bar dataKey="wasted" name="Wasted" fill={STATUS_META.EXPIRED.color} radius={[3, 3, 0, 0]} />
                <Bar dataKey="expired" name="Expired before use" fill="#fb923c" radius={[3, 3, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="card p-5">
          <h2 className="mb-4 font-bold text-green-950">Category distribution (in stock)</h2>
          {report.categoryDistribution.length === 0 ? (
            <p className="py-20 text-center text-sm text-stone-500">No items in stock.</p>
          ) : (
            <div className="h-72">
              <ResponsiveContainer>
                <BarChart data={report.categoryDistribution} layout="vertical" margin={{ left: 30, right: 10 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e7e5e4" horizontal={false} />
                  <XAxis type="number" allowDecimals={false} fontSize={12} />
                  <YAxis type="category" dataKey="category" width={100} fontSize={12} />
                  <Tooltip />
                  <Legend />
                  <Bar dataKey="fresh" name="Fresh" stackId="s" fill={STATUS_META.FRESH.color} />
                  <Bar dataKey="expiringSoon" name="Expiring soon" stackId="s" fill={STATUS_META.EXPIRING_SOON.color} />
                  <Bar dataKey="expired" name="Expired" stackId="s" fill={STATUS_META.EXPIRED.color} radius={[0, 4, 4, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>
      </div>

      <div className="card p-5">
        <h2 className="mb-3 font-bold text-red-700">Expired items still in stock</h2>
        {report.expiredItems.length === 0 ? (
          <p className="text-sm text-stone-500">None — nice work.</p>
        ) : (
          <table className="w-full text-left text-sm">
            <thead className="text-xs uppercase tracking-wide text-stone-500">
              <tr><th className="py-2">Item</th><th>Category</th><th>Expired on</th><th></th></tr>
            </thead>
            <tbody className="divide-y divide-stone-100">
              {report.expiredItems.map((f) => (
                <tr key={f.id}>
                  <td className="py-2 font-medium">{f.name}</td>
                  <td className="text-stone-600">{f.categoryName ?? '—'}</td>
                  <td className="text-stone-600">{formatDate(f.expiryDate)}</td>
                  <td className="text-right text-xs font-bold text-red-600">{daysLabel(f.daysRemaining)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
}
