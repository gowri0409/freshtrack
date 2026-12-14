import { useEffect, useState } from 'react';
import { Link, NavLink, Outlet, useLocation } from 'react-router-dom';
import {
  BarChart3, Bell, LayoutDashboard, Menu, PanelLeftClose, PanelLeftOpen, ShoppingBasket, Tags, UserCircle, X,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';

const NAV = [
  { to: '/', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/inventory', label: 'Inventory', icon: ShoppingBasket },
  { to: '/categories', label: 'Categories', icon: Tags },
  { to: '/reports', label: 'Reports', icon: BarChart3 },
  { to: '/settings', label: 'Alerts', icon: Bell },
  { to: '/profile', label: 'My profile', icon: UserCircle },
];

const COLLAPSE_KEY = 'freshtrack.sidebar-collapsed';

export default function Layout() {
  const { user } = useAuth();
  // Desktop: the user chooses to show the full sidebar or a slim icon rail (remembered in the browser).
  const [collapsed, setCollapsed] = useState(() => localStorage.getItem(COLLAPSE_KEY) === '1');
  // Mobile: a slide-in drawer.
  const [drawerOpen, setDrawerOpen] = useState(false);
  const location = useLocation();

  useEffect(() => localStorage.setItem(COLLAPSE_KEY, collapsed ? '1' : '0'), [collapsed]);
  useEffect(() => setDrawerOpen(false), [location.pathname]);

  return (
    <div className="min-h-screen bg-cream lg:flex">
      {/* Desktop sidebar */}
      <aside
        className={`sticky top-0 z-20 hidden h-screen shrink-0 flex-col bg-gradient-to-b from-green-900 to-green-950 text-green-50 transition-[width] duration-300 lg:flex ${
          collapsed ? 'w-20' : 'w-64'
        }`}
      >
        <div className={`px-4 pt-5 ${collapsed ? 'flex justify-center' : ''}`}>
          <Brand compact={collapsed} />
        </div>
        {/* Round handle on the sidebar's edge: opens / closes the side panel */}
        <button
          className="absolute -right-3.5 top-8 z-10 flex h-7 w-7 items-center justify-center rounded-full border border-stone-200 bg-white text-green-700 shadow-md transition hover:scale-110 hover:bg-green-50"
          onClick={() => setCollapsed((c) => !c)}
          title={collapsed ? 'Open side panel' : 'Close side panel'}
          aria-label={collapsed ? 'Open side panel' : 'Close side panel'}
        >
          {collapsed ? <PanelLeftOpen size={15} /> : <PanelLeftClose size={15} />}
        </button>
        <NavItems collapsed={collapsed} />
        <ProfileChip name={user!.name} email={user!.email} collapsed={collapsed} />
      </aside>

      {/* Mobile top bar */}
      <header className="sticky top-0 z-30 flex items-center justify-between bg-green-900 px-4 py-3 text-white lg:hidden">
        <Brand />
        <button className="rounded-lg p-2 hover:bg-white/10" onClick={() => setDrawerOpen(true)} aria-label="Open menu">
          <Menu size={22} />
        </button>
      </header>

      {/* Mobile drawer */}
      <div className={`fixed inset-0 z-40 lg:hidden ${drawerOpen ? '' : 'pointer-events-none'}`}>
        <div
          className={`absolute inset-0 bg-black/40 transition-opacity ${drawerOpen ? 'opacity-100' : 'opacity-0'}`}
          onClick={() => setDrawerOpen(false)}
        />
        <aside
          className={`absolute inset-y-0 left-0 flex w-72 flex-col bg-gradient-to-b from-green-900 to-green-950 text-green-50 shadow-xl transition-transform duration-300 ${
            drawerOpen ? 'translate-x-0' : '-translate-x-full'
          }`}
        >
          <div className="flex items-center justify-between px-4 pt-5">
            <Brand />
            <button className="rounded-lg p-2 hover:bg-white/10" onClick={() => setDrawerOpen(false)} aria-label="Close menu">
              <X size={20} />
            </button>
          </div>
          <NavItems collapsed={false} />
          <ProfileChip name={user!.name} email={user!.email} collapsed={false} />
        </aside>
      </div>

      <main className="min-w-0 flex-1 p-4 sm:p-6 lg:p-8">
        <div className="mx-auto max-w-6xl">
          <Outlet />
        </div>
      </main>
    </div>
  );
}

function NavItems({ collapsed }: { collapsed: boolean }) {
  return (
    <nav className="mt-8 flex flex-1 flex-col gap-1 px-3">
      {NAV.map(({ to, label, icon: Icon }) => (
        <NavLink
          key={to}
          to={to}
          end={to === '/'}
          title={collapsed ? label : undefined}
          className={({ isActive }) =>
            `group flex items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition ${
              collapsed ? 'justify-center' : ''
            } ${
              isActive
                ? 'bg-white text-green-900 shadow-sm'
                : 'text-green-100/80 hover:bg-white/10 hover:text-white'
            }`
          }
        >
          {({ isActive }) => (
            <>
              <Icon size={20} className={isActive ? 'text-green-600' : ''} />
              {!collapsed && <span>{label}</span>}
            </>
          )}
        </NavLink>
      ))}
    </nav>
  );
}

function Brand({ compact = false }: { compact?: boolean }) {
  return (
    <Link to="/" className="flex min-w-0 items-center gap-2.5">
      <img src="/logo.png" alt="FreshTrack" className="h-10 w-10 shrink-0 rounded-xl bg-white shadow" />
      {!compact && (
        <div className="leading-tight">
          <div className="text-lg font-bold leading-tight tracking-tight text-white">FreshTrack</div>
          <div className="whitespace-nowrap text-[11px] text-green-200/80">Track Freshness · Reduce Waste</div>
        </div>
      )}
    </Link>
  );
}

function ProfileChip({ name, email, collapsed }: { name: string; email: string; collapsed: boolean }) {
  const initials = name.split(/\s+/).filter(Boolean).slice(0, 2).map((p) => p[0]!.toUpperCase()).join('');
  return (
    <Link
      to="/profile"
      title="My profile"
      className={`m-3 flex items-center gap-3 rounded-xl bg-white/10 p-2.5 transition hover:bg-white/15 ${collapsed ? 'justify-center' : ''}`}
    >
      <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-orange-500 text-sm font-bold text-white">
        {initials || '?'}
      </span>
      {!collapsed && (
        <span className="min-w-0">
          <span className="block truncate text-sm font-semibold text-white">{name}</span>
          <span className="block truncate text-xs text-green-200/80">{email}</span>
        </span>
      )}
    </Link>
  );
}
