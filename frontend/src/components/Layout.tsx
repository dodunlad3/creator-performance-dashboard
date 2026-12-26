import { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';

const NAV_ITEMS = [
  { to: '/', label: 'Dashboard', icon: '▦' },
  { to: '/livestreams', label: 'Livestreams', icon: '⦿' },
  { to: '/videos', label: 'Videos', icon: '▶' },
  { to: '/ideas', label: 'Idea board', icon: '✎' },
  { to: '/analytics', label: 'Analytics', icon: '∿' },
  { to: '/settings', label: 'Settings', icon: '⚙' },
];

function NavLinks({ onNavigate }: { onNavigate?: () => void }) {
  return (
    <nav aria-label="Main navigation" className="flex flex-col gap-1">
      {NAV_ITEMS.map((item) => (
        <NavLink
          key={item.to}
          to={item.to}
          end={item.to === '/'}
          onClick={onNavigate}
          className={({ isActive }) =>
            `flex items-center gap-3 rounded-lg px-3 py-2 text-sm transition ${
              isActive
                ? 'bg-accent/15 font-medium text-indigo-300'
                : 'text-slate-400 hover:bg-panel-2 hover:text-slate-200'
            }`
          }
        >
          <span aria-hidden="true" className="w-4 text-center">
            {item.icon}
          </span>
          {item.label}
        </NavLink>
      ))}
    </nav>
  );
}

export default function Layout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [mobileOpen, setMobileOpen] = useState(false);

  const handleLogout = async () => {
    await logout();
    navigate('/login');
  };

  return (
    <div className="min-h-screen lg:flex">
      {/* Desktop sidebar */}
      <aside className="hidden w-60 shrink-0 flex-col border-r border-edge bg-panel/60 p-4 lg:flex">
        <div className="mb-8 px-2">
          <p className="text-lg font-bold text-slate-100">
            Creator<span className="text-accent">Dash</span>
          </p>
          <p className="text-xs text-slate-500">Performance tracker</p>
        </div>
        <NavLinks />
        <div className="mt-auto border-t border-edge pt-4">
          <p className="truncate px-2 text-sm text-slate-300">{user?.displayName}</p>
          <p className="truncate px-2 text-xs text-slate-500">{user?.email}</p>
          <button
            onClick={handleLogout}
            className="mt-2 w-full rounded-lg px-3 py-2 text-left text-sm text-slate-400 hover:bg-panel-2 hover:text-slate-200"
          >
            Sign out
          </button>
        </div>
      </aside>

      {/* Mobile header */}
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex items-center justify-between border-b border-edge bg-panel/60 px-4 py-3 lg:hidden">
          <p className="text-base font-bold text-slate-100">
            Creator<span className="text-accent">Dash</span>
          </p>
          <button
            aria-label={mobileOpen ? 'Close menu' : 'Open menu'}
            aria-expanded={mobileOpen}
            onClick={() => setMobileOpen((open) => !open)}
            className="rounded-md border border-edge px-3 py-1.5 text-sm text-slate-300"
          >
            {mobileOpen ? 'Close' : 'Menu'}
          </button>
        </header>
        {mobileOpen && (
          <div className="border-b border-edge bg-panel px-4 py-3 lg:hidden">
            <NavLinks onNavigate={() => setMobileOpen(false)} />
            <button
              onClick={handleLogout}
              className="mt-2 w-full rounded-lg px-3 py-2 text-left text-sm text-slate-400 hover:bg-panel-2"
            >
              Sign out
            </button>
          </div>
        )}
        <main className="mx-auto w-full max-w-6xl flex-1 px-4 py-6 lg:px-8">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
