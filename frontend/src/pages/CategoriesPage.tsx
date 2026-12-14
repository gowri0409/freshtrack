import { Pencil, Plus, Tags, Trash2 } from 'lucide-react';
import { useEffect, useState, type FormEvent } from 'react';
import { errorText } from '../api/client';
import { categoryApi } from '../api/endpoints';
import type { Category } from '../api/types';
import Alert from '../components/Alert';

export default function CategoriesPage() {
  const [categories, setCategories] = useState<Category[]>([]);
  const [name, setName] = useState('');
  const [editingId, setEditingId] = useState<number | null>(null);
  const [editName, setEditName] = useState('');
  const [error, setError] = useState<string | null>(null);

  const load = () => categoryApi.list().then(setCategories).catch((e) => setError(errorText(e)));
  useEffect(() => { load(); }, []);

  const run = async (fn: () => Promise<unknown>) => {
    setError(null);
    try { await fn(); await load(); return true; } catch (e) { setError(errorText(e)); return false; }
  };

  const add = async (e: FormEvent) => {
    e.preventDefault();
    if (await run(() => categoryApi.create(name))) setName('');
  };

  const save = async (id: number) => {
    if (await run(() => categoryApi.rename(id, editName))) setEditingId(null);
  };

  const remove = (c: Category) => {
    const msg = c.itemCount > 0
      ? `Delete "${c.name}"? Its ${c.itemCount} item(s) will be kept as uncategorized.`
      : `Delete "${c.name}"?`;
    if (confirm(msg)) run(() => categoryApi.remove(c.id));
  };

  return (
    <div className="space-y-5">
      <div>
        <h1 className="page-title">Categories</h1>
        <p className="page-subtitle">Group your food so reports show where waste happens.</p>
      </div>
      {error && <Alert>{error}</Alert>}

      <form onSubmit={add} className="card flex gap-2 p-4">
        <input className="input" placeholder="New category, e.g. Snacks" required maxLength={60} value={name} onChange={(e) => setName(e.target.value)} />
        <button className="btn-primary shrink-0"><Plus size={18} /> Add</button>
      </form>

      <ul className="card divide-y divide-stone-100">
        {categories.map((c) => (
          <li key={c.id} className="flex items-center justify-between gap-3 px-4 py-3">
            {editingId === c.id ? (
              <form className="flex flex-1 gap-2" onSubmit={(e) => { e.preventDefault(); save(c.id); }}>
                <input className="input" autoFocus required maxLength={60} value={editName} onChange={(e) => setEditName(e.target.value)} />
                <button className="btn-primary">Save</button>
                <button type="button" className="btn-secondary" onClick={() => setEditingId(null)}>Cancel</button>
              </form>
            ) : (
              <>
                <div className="flex items-center gap-3">
                  <span className="rounded-xl bg-green-100 p-2 text-green-700"><Tags size={18} /></span>
                  <div>
                  <div className="font-semibold">{c.name}</div>
                  <div className="text-xs text-stone-500">{c.itemCount} item{c.itemCount === 1 ? '' : 's'} in stock</div>
                  </div>
                </div>
                <div className="flex gap-1">
                  <button className="btn-ghost" onClick={() => { setEditingId(c.id); setEditName(c.name); }}><Pencil size={15} /> Rename</button>
                  <button className="btn-ghost text-red-600 hover:bg-red-50" onClick={() => remove(c)}><Trash2 size={15} /> Delete</button>
                </div>
              </>
            )}
          </li>
        ))}
        {categories.length === 0 && <li className="p-6 text-center text-sm text-stone-500">No categories yet.</li>}
      </ul>
    </div>
  );
}
