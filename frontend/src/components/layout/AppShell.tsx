import React, { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import {
  FileCheck2,
  FileText,
  Kanban,
  LayoutDashboard,
  ListTodo,
  LogOut,
  Menu,
  Moon,
  Plus,
  Presentation,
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
  icon: React.ComponentType<{ className?: string }>;
  match: (pathname: string, search: string) => boolean;
}

const coreNav: NavItem[] = [
  {
    to: '/dashboard',
    label: 'Dashboard',
    icon: LayoutDashboard,
    match: (p) => p === '/dashboard',
  },
  {
    to: '/assignments',
    label: 'File Checker',
    icon: FileCheck2,
    match: (p) => p.startsWith('/assignments'),
  },
  {
    to: '/reports',
    label: 'Reports',
    icon: FileText,
    match: (p) => p.startsWith('/reports'),
  },
];

const teamNav: NavItem[] = [
  {
    to: '/groups',
    label: 'Group Workspaces',
    icon: Users,
    match: (p) => p.startsWith('/groups'),
  },
  {
    to: '/tasks?tab=board',
    label: 'Group Tasks',
    icon: Kanban,
    match: (p, s) => p.startsWith('/tasks') && new URLSearchParams(s).get('tab') !== 'my',
  },
  {
    to: '/tasks?tab=my',
    label: 'My Tasks & Timer',
    icon: ListTodo,
    match: (p, s) => p.startsWith('/tasks') && new URLSearchParams(s).get('tab') === 'my',
  },
  {
    to: '/presentations',
    label: 'Presentation Planner',
    icon: Presentation,
    match: (p) => p.startsWith('/presentations'),
  },
];

const accountNav: NavItem[] = [
  {
    to: '/settings',
    label: 'Profile & Settings',
    icon: Settings,
    match: (p) => p.startsWith('/settings'),
  },
];

function getBreadcrumbTitle(pathname: string, search: string): string {
  if (pathname === '/dashboard') return 'Dashboard';
  if (pathname === '/assignments') return 'File Checker';
  if (pathname === '/assignments/new') return 'File Checker / New Assignment';
  if (pathname.includes('/upload')) return 'File Checker / Upload File A & File B';
  if (pathname.includes('/requirements')) return 'File Checker / Review Requirements';
  if (pathname.includes('/analysis')) return 'File Checker / Run Analysis';
  if (pathname.includes('/results')) return 'File Checker / Split-View Results';
  if (pathname.includes('/quality') || pathname.includes('/history')) {
    return 'File Checker / Quality & History';
  }
  if (pathname.startsWith('/groups')) return 'Group Workspaces';
  if (pathname.startsWith('/tasks')) {
    return new URLSearchParams(search).get('tab') === 'my'
      ? 'My Tasks & Rehearsal Timer'
      : 'Group Tasks (Kanban)';
  }
  if (pathname.startsWith('/presentations')) return 'Presentation Role Planner';
  if (pathname.startsWith('/reports')) return 'Reports';
  if (pathname.startsWith('/settings')) return 'Profile & Settings';
  return 'Workspace';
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

  const renderSection = (title: string, items: NavItem[]) => (
    <div className="space-y-1">
      <p className="px-3 text-[11px] font-semibold uppercase tracking-wider text-muted-foreground">
        {title}
      </p>
      {items.map((item) => {
        const Icon = item.icon;
        const active = item.match(location.pathname, location.search);
        return (
          <Link
            key={item.to}
            to={item.to}
            className={cn(
              'flex items-center gap-2.5 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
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
    </div>
  );

  const sidebarContent = (
    <>
      <div className="h-16 px-5 flex items-center justify-between border-b border-border">
        <Link to="/dashboard" className="flex items-center gap-2.5 font-semibold tracking-tight text-base">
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

      <nav className="flex-1 p-3 space-y-5 overflow-y-auto" aria-label="Main navigation">
        {renderSection('Review & Check', coreNav)}
        {renderSection('Group & Presentation', teamNav)}
        {renderSection('Account', accountNav)}
      </nav>

      <div className="p-3 border-t border-border space-y-2">
        <div className="px-3 py-1.5">
          <p className="text-sm font-medium truncate">{user?.fullName}</p>
          <p className="text-xs text-muted-foreground truncate">{user?.email}</p>
        </div>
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
      <aside className="hidden md:flex md:w-64 md:flex-col md:fixed md:inset-y-0 border-r border-border bg-surface z-20">
        {sidebarContent}
      </aside>

      {/* Mobile Drawer */}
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

      {/* Main Content Area */}
      <div className="flex-1 flex flex-col min-w-0 md:pl-64">
        <header className="sticky top-0 z-10 h-16 px-4 sm:px-8 border-b border-border bg-surface/90 backdrop-blur-xs flex items-center justify-between gap-3">
          <div className="flex items-center gap-3 min-w-0">
            <Button
              variant="outline"
              size="icon"
              className="md:hidden shrink-0"
              onClick={() => setMobileMenuOpen(true)}
              aria-label="Open navigation menu"
            >
              <Menu className="h-4 w-4" />
            </Button>
            <p className="text-sm font-medium text-muted-foreground truncate">
              {getBreadcrumbTitle(location.pathname, location.search)}
            </p>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            <Link to="/assignments/new">
              <Button size="sm">
                <Plus className="h-3.5 w-3.5" />
                <span className="hidden sm:inline">Check New Files</span>
                <span className="sm:hidden">Check</span>
              </Button>
            </Link>
            <Button
              variant="ghost"
              size="icon"
              className="md:hidden"
              onClick={toggleTheme}
              aria-label="Toggle theme"
            >
              {theme === 'dark' ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
            </Button>
          </div>
        </header>

        <main className="flex-1 p-5 sm:p-8 max-w-7xl w-full mx-auto">{children}</main>
      </div>
    </div>
  );
}
