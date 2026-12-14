import { useState, type FormEvent } from 'react';
import { errorText } from '../api/client';
import { foodApi } from '../api/endpoints';
import type { Category, FoodItem, FoodItemRequest } from '../api/types';
import Alert from './Alert';
import Modal from './Modal';

const UNITS = ['pcs', 'g', 'kg', 'ml', 'L', 'pack', 'bottle', 'can', 'box', 'dozen'];

function isoDate(offsetDays = 0) {
  const d = new Date();
  d.setDate(d.getDate() + offsetDays);
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

interface Props {
  item?: FoodItem;
  categories: Category[];
  onClose: () => void;
  onSaved: (item: FoodItem) => void;
}

export default function FoodFormModal({ item, categories, onClose, onSaved }: Props) {
  const [form, setForm] = useState({
    name: item?.name ?? '',
    categoryId: item?.categoryId?.toString() ?? '',
    quantity: item?.quantity?.toString() ?? '1',
    unit: item?.unit ?? 'pcs',
    purchaseDate: item?.purchaseDate ?? isoDate(),
    expiryDate: item?.expiryDate ?? isoDate(7),
    notes: item?.notes ?? '',
  });
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const set = (key: keyof typeof form) => (e: React.ChangeEvent<HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement>) =>
    setForm((f) => ({ ...f, [key]: e.target.value }));

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    setSaving(true);
    const payload: FoodItemRequest = {
      name: form.name,
      categoryId: form.categoryId ? Number(form.categoryId) : null,
      quantity: form.quantity ? Number(form.quantity) : null,
      unit: form.unit || null,
      purchaseDate: form.purchaseDate || null,
      expiryDate: form.expiryDate,
      notes: form.notes || null,
    };
    try {
      const saved = item ? await foodApi.update(item.id, payload) : await foodApi.create(payload);
      onSaved(saved);
    } catch (err) {
      setError(errorText(err));
    } finally {
      setSaving(false);
    }
  };

  return (
    <Modal title={item ? 'Edit food item' : 'Add food item'} onClose={onClose}>
      <form onSubmit={submit} className="space-y-4">
        {error && <Alert>{error}</Alert>}
        <div>
          <label className="label" htmlFor="name">Name</label>
          <input id="name" className="input" required maxLength={120} value={form.name} onChange={set('name')}
                 placeholder="e.g. Whole milk" autoFocus />
        </div>
        <div>
          <label className="label" htmlFor="category">Category</label>
          <select id="category" className="input" value={form.categoryId} onChange={set('categoryId')}>
            <option value="">Uncategorized</option>
            {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
        </div>
        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className="label" htmlFor="quantity">Quantity</label>
            <input id="quantity" type="number" min="0.01" step="any" className="input" value={form.quantity} onChange={set('quantity')} />
          </div>
          <div>
            <label className="label" htmlFor="unit">Unit</label>
            <select id="unit" className="input" value={form.unit} onChange={set('unit')}>
              {UNITS.map((u) => <option key={u}>{u}</option>)}
            </select>
          </div>
        </div>
        <div className="grid grid-cols-2 gap-3">
          <div>
            <label className="label" htmlFor="purchase">Purchase date</label>
            <input id="purchase" type="date" className="input" max={isoDate()} value={form.purchaseDate} onChange={set('purchaseDate')} />
          </div>
          <div>
            <label className="label" htmlFor="expiry">Expiry date</label>
            <input id="expiry" type="date" required className="input" value={form.expiryDate} onChange={set('expiryDate')} />
          </div>
        </div>
        <div>
          <label className="label" htmlFor="notes">Notes</label>
          <textarea id="notes" rows={2} maxLength={500} className="input" value={form.notes} onChange={set('notes')}
                    placeholder="Storage location, brand…" />
        </div>
        <div className="flex justify-end gap-2 pt-2">
          <button type="button" className="btn-secondary" onClick={onClose}>Cancel</button>
          <button type="submit" className="btn-primary" disabled={saving}>{saving ? 'Saving…' : item ? 'Save changes' : 'Add item'}</button>
        </div>
      </form>
    </Modal>
  );
}
