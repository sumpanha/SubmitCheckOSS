import React, { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import {
  FileCheck2,
  FileText,
  Home,
  ListTodo,
  LogOut,
  Menu,
  Moon,
  Plus,
  Settings,
  Sun,
  Users,
  X,
} from 'lucide-react';
import { useAuth } from '@/context/AuthContext';
import { useTheme } from '@/context/ThemeContext';
import { Button } from '@/components/ui/button';
import { cn } from '@/lib/utils';

interface NavItem {
  to: string;
  label: string;
  shortLabel: string;
  icon: React.ComponentType<{ className?: string }>;
  match: (pathname: string) => boolean;
}

const navItems: NavItem[] = [
  {
    to: '/dashboard',
    label: 'Home',
    shortLabel: 'Home',
    icon: Home,
    match: (p) => p === '/dashboard',
  },
  {
    to: '/check',
    label: 'File Checker',
    shortLabel: 'Check',
    icon: FileCheck2,
    match: (p) => p.startsWith('/check') || p.startsWith('/assignments'),
  },
  {
    to: '/workspace',
    label: 'Group & Presentations',
    shortLabel: 'Group',
    icon: Users,
    match: (p) =>
      p.startsWith('/workspace') ||
      p.startsWith('/groups') ||
      p.startsWith('/tasks') ||
      p.startsWith('/presentations'),
  },
  {
    to: '/my-tasks',
    label: 'My Tasks & Timer',
    shortLabel: 'My Tasks',
    icon: ListTodo,
    match: (p) => p.startsWith('/my-tasks'),
  },
  {
    to: '/reports',
    label: 'Reports',
    shortLabel: 'Reports',
    icon: FileText,
    match: (p) => p.startsWith('/reports'),
  },
];

function getPageTitle(pathname: string): string {
  if (pathname === '/dashboard') return 'Home';
  if (pathname.startsWith('/check') || pathname.startsWith('/assignments')) return 'File Checker';
  if (
    pathname.startsWith('/workspace') ||
    pathname.startsWith('/groups') ||
    pathname.startsWith('/tasks') ||
    pathname.startsWith('/presentations')
  ) {
    return 'Group & Presentations';
  }
  if (pathname.startsWith('/my-tasks')) return 'My Tasks & Timer';
  if (pathname.startsWith('/reports')) return 'Reports';
  if (pathname.startsWith('/settings')) return 'Settings';
  return 'SubmitCheck';
}

export function AppShell({ children }: { children: React.ReactNode }) {
  const { user, logout } = useAuth();
  const { theme, toggleTheme } = useTheme();
  const navigate = useNavigate();
  const location = useLocation();
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  useEffect(() => {
    setMobileMenuOpen(false);
  }, [location.pathname, location.search]);

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const sidebarContent = (
    <>
      <div className="h-16 px-5 flex items-center justify-between border-b border-border">
        <Link
          to="/dashboard"
          className="flex items-center gap-2.5 font-semibold tracking-tight text-base"
        >
          <img src="/favicon.svg" alt="SubmitCheck logo" className="h-8 w-8 rounded-lg" />
          <span>SubmitCheck</span>
        </Link>
        <Button
          variant="ghost"
          size="icon"
          className="md:hidden"
          onClick={() => setMobileMenuOpen(false)}
          aria-label="Close navigation menu"
        >
          <X className="h-4 w-4" />
        </Button>
      </div>

      <nav className="flex-1 p-3 space-y-1 overflow-y-auto" aria-label="Main navigation">
        {navItems.map((item) => {
          const Icon = item.icon;
          const active = item.match(location.pathname);
          return (
            <Link
              key={item.to}
              to={item.to}
              className={cn(
                'flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition-colors',
                active
                  ? 'bg-primary text-primary-foreground shadow-xs'
                  : 'text-muted-foreground hover:bg-surface-muted hover:text-foreground'
              )}
            >
              <Icon className="h-4 w-4 shrink-0" />
              <span>{item.label}</span>
            </Link>
          );
        })}
      </nav>

      <div className="p-3 border-t border-border space-y-2">
        <Link
          to="/settings"
          className={cn(
            'flex items-center gap-2.5 rounded-lg px-3 py-2 text-sm transition-colors',
            location.pathname.startsWith('/settings')
              ? 'bg-surface-muted text-foreground font-medium'
              : 'text-muted-foreground hover:bg-surface-muted hover:text-foreground'
          )}
        >
          <Settings className="h-4 w-4 shrink-0" />
          <div className="min-w-0 flex-1">
            <p className="text-sm font-medium text-foreground truncate">{user?.fullName}</p>
            <p className="text-[11px] text-muted-foreground truncate">Settings &amp; Privacy</p>
          </div>
        </Link>
        <div className="flex items-center gap-2 px-1">
          <Button
            variant="outline"
            size="sm"
            className="flex-1"
            onClick={toggleTheme}
            aria-label="Toggle color theme"
          >
            {theme === 'dark' ? <Sun className="h-3.5 w-3.5" /> : <Moon className="h-3.5 w-3.5" />}
            {theme === 'dark' ? 'Light' : 'Dark'}
          </Button>
          <Button variant="ghost" size="sm" onClick={handleLogout} aria-label="Sign out">
            <LogOut className="h-3.5 w-3.5" />
          </Button>
        </div>
      </div>
    </>
  );

  return (
    <div className="min-h-screen flex bg-background text-foreground">
      {/* Desktop Sidebar */}
      <aside className="hidden md:flex md:w-60 md:flex-col md:fixed md:inset-y-0 border-r border-border bg-surface z-20">
        {sidebarContent}
      </aside>

      {/* Mobile Slide-Over Drawer */}
      {mobileMenuOpen && (
        <div className="fixed inset-0 z-40 md:hidden flex">
          <div
            className="fixed inset-0 bg-black/50 backdrop-blur-xs"
            onClick={() => setMobileMenuOpen(false)}
            aria-hidden="true"
          />
          <aside className="relative w-72 max-w-[85vw] flex flex-col bg-surface border-r border-border z-50">
            {sidebarContent}
          </aside>
        </div>
      )}

      {/* Main Content */}
      <div className="flex-1 flex flex-col min-w-0 md:pl-60 pb-16 md:pb-0">
        <header className="sticky top-0 z-10 h-14 px-4 sm:px-8 border-b border-border bg-surface/90 backdrop-blur-xs flex items-center justify-between gap-3">
          <div className="flex items-center gap-3 min-w-0">
            <Button
              variant="outline"
              size="icon"
              className="md:hidden shrink-0 h-8 w-8"
              onClick={() => setMobileMenuOpen(true)}
              aria-label="Open navigation menu"
            >
              <Menu className="h-4 w-4" />
            </Button>
            <span className="text-sm font-semibold truncate">
              {getPageTitle(location.pathname)}
            </span>
          </div>

          <Link to="/check">
            <Button size="sm">
              <Plus className="h-3.5 w-3.5" />
              New Check
            </Button>
          </Link>
        </header>

        <main className="flex-1 p-4 sm:p-8 max-w-6xl w-full mx-auto">{children}</main>
      </div>

      {/* Mobile Bottom Navigation Bar */}
      <nav
        aria-label="Mobile navigation"
        className="md:hidden fixed bottom-0 inset-x-0 z-30 h-16 border-t border-border bg-surface/95 backdrop-blur-xs grid grid-cols-5"
      >
        {navItems.map((item) => {
          const Icon = item.icon;
          const active = item.match(location.pathname);
          return (
            <Link
              key={item.to}
              to={item.to}
              className={cn(
                'flex flex-col items-center justify-center gap-1 text-[10px] font-medium',
                active ? 'text-primary' : 'text-muted-foreground'
              )}
            >
              <Icon className="h-4 w-4" />
              <span>{item.shortLabel}</span>
            </Link>
          );
        })}
      </nav>
    </div>
  );
}
