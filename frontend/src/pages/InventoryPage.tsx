import { Check, Pencil, Plus, RotateCcw, Search, Trash2, type LucideIcon, Layers } from 'lucide-react';
import { useCallback, useEffect, useMemo, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { errorText } from '../api/client';
import { categoryApi, foodApi, type FoodQuery } from '../api/endpoints';
import type { Category, ExpiryStatus, FoodItem } from '../api/types';
import Alert from '../components/Alert';
import FoodFormModal from '../components/FoodFormModal';
import StatusBadge, { daysLabel, formatDate, STATUS_META } from '../components/StatusBadge';

type View = 'ACTIVE' | 'CONSUMED' | 'WASTED';

const ALL_TAB = { label: 'All items', icon: Layers, solid: 'bg-green-950 text-white', soft: 'bg-white text-green-950 border-stone-200' };

export default function InventoryPage() {
  const [params, setParams] = useSearchParams();
  const status = (params.get('status') ?? '') as ExpiryStatus | '';
  const [view, setView] = useState<View>('ACTIVE');
  const [categoryId, setCategoryId] = useState('');
  const [search, setSearch] = useState('');
  const [allItems, setAllItems] = useState<FoodItem[] | null>(null);
  const [categories, setCategories] = useState<Category[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [editing, setEditing] = useState<FoodItem | 'new' | null>(params.get('add') ? 'new' : null);

  // Load every item for the view/category/search, then split by status here so each tab can show its count.
  const load = useCallback(() => {
    const query: FoodQuery = { disposition: view };
    if (categoryId) query.categoryId = Number(categoryId);
    if (search.trim()) query.q = search.trim();
    foodApi.list(query).then(setAllItems).catch((e) => setError(errorText(e)));
  }, [view, categoryId, search]);

  useEffect(() => {
    const t = setTimeout(load, 200); // debounce the search box
    return () => clearTimeout(t);
  }, [load]);

  useEffect(() => {
    categoryApi.list().then(setCategories).catch(() => {});
  }, []);

  const counts = useMemo(() => {
    const c = { FRESH: 0, EXPIRING_SOON: 0, EXPIRED: 0 } as Record<ExpiryStatus, number>;
    allItems?.forEach((f) => c[f.status]++);
    return c;
  }, [allItems]);
  const items = allItems && (status ? allItems.filter((f) => f.status === status) : allItems);

  const setStatus = (s: string) => {
    const next = new URLSearchParams(params);
    if (s) next.set('status', s); else next.delete('status');
    next.delete('add');
    setParams(next, { replace: true });
  };

  const act = async (fn: () => Promise<unknown>) => {
    setError(null);
    try {
      await fn();
      load();
    } catch (e) {
      setError(errorText(e));
    }
  };

  const remove = (f: FoodItem) => {
    if (confirm(`Delete "${f.name}" permanently? Use "Wasted" instead if you threw it away, so it counts in your reports.`)) {
      act(() => foodApi.remove(f.id));
    }
  };

  const closeModal = () => {
    setEditing(null);
    if (params.get('add')) {
      const next = new URLSearchParams(params);
      next.delete('add');
      setParams(next, { replace: true });
    }
  };

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="page-title">Food inventory</h1>
          <p className="page-subtitle">Sorted by expiry date, soonest first.</p>
        </div>
        <button className="btn-primary" onClick={() => setEditing('new')}><Plus size={18} /> Add food</button>
      </div>

      {error && <Alert>{error}</Alert>}

      {/* Big, coloured status tabs */}
      <div className="grid grid-cols-2 gap-3 md:grid-cols-4">
        <StatusTab
          active={status === ''} onClick={() => setStatus('')}
          icon={ALL_TAB.icon} label={ALL_TAB.label} count={allItems?.length ?? 0}
          solid={ALL_TAB.solid} soft={ALL_TAB.soft}
        />
        {(Object.keys(STATUS_META) as ExpiryStatus[]).map((s) => {
          const m = STATUS_META[s];
          return (
            <StatusTab
              key={s} active={status === s} onClick={() => setStatus(s)}
              icon={m.icon} label={m.label} count={counts[s]}
              solid={m.badge} soft={`${m.soft} ${m.text} border-transparent`}
              pulse={s === 'EXPIRED' && counts[s] > 0}
            />
          );
        })}
      </div>

      <div className="card flex flex-col gap-3 p-4 md:flex-row md:items-center">
        <div className="flex gap-1 rounded-xl bg-stone-100 p-1">
          {(['ACTIVE', 'CONSUMED', 'WASTED'] as View[]).map((v) => (
            <button key={v} onClick={() => setView(v)}
              className={`rounded-lg px-3 py-1.5 text-sm font-semibold transition ${view === v ? 'bg-white text-green-800 shadow-sm' : 'text-stone-500 hover:text-stone-800'}`}>
              {v === 'ACTIVE' ? 'In stock' : v === 'CONSUMED' ? 'Consumed' : 'Wasted'}
            </button>
          ))}
        </div>
        <div className="relative md:max-w-xs md:flex-1">
          <Search size={16} className="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-stone-400" />
          <input className="input pl-9" placeholder="Search by name…" value={search} onChange={(e) => setSearch(e.target.value)} />
        </div>
        <select className="input md:max-w-xs" value={categoryId} onChange={(e) => setCategoryId(e.target.value)}>
          <option value="">All categories</option>
          {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
      </div>

      {!items ? (
        <p className="text-stone-500">Loading…</p>
      ) : items.length === 0 ? (
        <div className="card p-10 text-center text-sm text-stone-500">No items match these filters.</div>
      ) : (
        <div className="card overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-stone-200 bg-green-50/60 text-xs uppercase tracking-wide text-green-900/70">
              <tr>
                <th className="px-4 py-3">Item</th>
                <th className="px-4 py-3">Category</th>
                <th className="px-4 py-3">Qty</th>
                <th className="px-4 py-3">Expiry</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-stone-100">
              {items.map((f) => {
                const m = STATUS_META[f.status];
                return (
                  <tr key={f.id} className={`${m.row} transition hover:brightness-[.98]`}>
                    <td className={`py-3 pl-5 pr-4 ${m.bar}`}>
                      <div className="font-semibold text-stone-900">{f.name}</div>
                      {f.notes && <div className="max-w-xs truncate text-xs text-stone-500">{f.notes}</div>}
                    </td>
                    <td className="px-4 py-3 text-stone-600">{f.categoryName ?? '—'}</td>
                    <td className="px-4 py-3 tabular-nums text-stone-600">{f.quantity} {f.unit}</td>
                    <td className="px-4 py-3">
                      <div>{formatDate(f.expiryDate)}</div>
                      <div className={`text-xs font-semibold ${f.disposition === 'ACTIVE' ? m.text : 'text-stone-500'}`}>
                        {f.disposition === 'ACTIVE' ? daysLabel(f.daysRemaining) : `${f.disposition.toLowerCase()} ${formatDate(f.dispositionDate)}`}
                      </div>
                    </td>
                    <td className="px-4 py-3"><StatusBadge status={f.status} /></td>
                    <td className="whitespace-nowrap px-4 py-3 text-right">
                      {f.disposition === 'ACTIVE' ? (
                        <>
                          <button className="btn-ghost text-green-700 hover:bg-green-100" title="Mark as eaten" onClick={() => act(() => foodApi.consume(f.id))}><Check size={15} /> Used</button>
                          <button className="btn-ghost text-orange-600 hover:bg-orange-100" title="Mark as thrown away" onClick={() => act(() => foodApi.waste(f.id))}><Trash2 size={15} /> Wasted</button>
                          <button className="btn-ghost" title="Edit" onClick={() => setEditing(f)}><Pencil size={15} /></button>
                        </>
                      ) : (
                        <button className="btn-ghost" onClick={() => act(() => foodApi.restore(f.id))}><RotateCcw size={15} /> Restore</button>
                      )}
                      <button className="btn-ghost text-red-600 hover:bg-red-100" title="Delete" onClick={() => remove(f)}><Trash2 size={15} /> Delete</button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}

      {editing && (
        <FoodFormModal
          item={editing === 'new' ? undefined : editing}
          categories={categories}
          onClose={closeModal}
          onSaved={() => { closeModal(); load(); }}
        />
      )}
    </div>
  );
}

function StatusTab({ active, onClick, icon: Icon, label, count, solid, soft, pulse = false }: {
  active: boolean; onClick: () => void; icon: LucideIcon; label: string; count: number; solid: string; soft: string; pulse?: boolean;
}) {
  return (
    <button
      onClick={onClick}
      aria-pressed={active}
      className={`flex items-center justify-between gap-2 rounded-2xl border px-4 py-3 text-left shadow-sm transition hover:-translate-y-0.5 ${
        active ? `${solid} border-transparent shadow-lg ring-4 ring-black/5` : soft
      }`}
    >
      <span className="flex items-center gap-2 text-sm font-bold">
        <Icon size={18} className={pulse && !active ? 'animate-pulse' : ''} />
        {label}
      </span>
      <span className={`min-w-[2rem] rounded-full px-2 py-0.5 text-center text-sm font-extrabold tabular-nums ${active ? 'bg-white/25' : 'bg-white/80'}`}>
        {count}
      </span>
    </button>
  );
}
