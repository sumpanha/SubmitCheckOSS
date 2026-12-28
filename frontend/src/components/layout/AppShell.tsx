import React from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
import {
  CheckSquare,
  FileCheck2,
  FileText,
  FolderPlus,
  LayoutDashboard,
  LogOut,
  Moon,
  Presentation,
  Settings,
  Sun,
  Users,
  Kanban,
} from 'lucide-react';
import { useAuth } from '@/context/AuthContext';
import { useTheme } from '@/context/ThemeContext';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';
import { cn } from '@/lib/utils';

const primaryNav = [
  { to: '/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/assignments/new', label: 'New Assignment', icon: FolderPlus },
  { to: '/reports', label: 'Reports', icon: FileText },
  { to: '/settings', label: 'Profile & Settings', icon: Settings },
];

const roadmapNav = [
  { to: '/groups', label: 'Group Workspace', icon: Users, phase: 'Phase 2' },
  { to: '/tasks', label: 'Task Board', icon: Kanban, phase: 'Phase 2' },
  { to: '/presentations', label: 'Presentation Planner', icon: Presentation, phase: 'Phase 2' },
];

export function AppShell({ children }: { children: React.ReactNode }) {
  const { user, logout } = useAuth();
  const { theme, toggleTheme } = useTheme();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <div className="min-h-screen flex bg-background text-foreground">
      <aside className="hidden md:flex md:w-64 md:flex-col border-r border-border bg-surface">
        <div className="h-16 px-5 flex items-center gap-2.5 border-b border-border">
          <div className="h-8 w-8 rounded-lg bg-primary text-primary-foreground flex items-center justify-center">
            <FileCheck2 className="h-4 w-4" />
          </div>
          <Link to="/dashboard" className="font-semibold tracking-tight text-base">
            SubmitCheck
          </Link>
        </div>

        <nav className="flex-1 p-3 space-y-6 overflow-y-auto" aria-label="Main navigation">
          <div className="space-y-1">
            <p className="px-3 text-[11px] font-semibold uppercase tracking-wider text-muted-foreground">
              Workspace
            </p>
            {primaryNav.map((item) => {
              const Icon = item.icon;
              return (
                <NavLink
                  key={item.to}
                  to={item.to}
                  className={({ isActive }) =>
                    cn(
                      'flex items-center gap-2.5 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
                      isActive
                        ? 'bg-surface-muted text-foreground'
                        : 'text-muted-foreground hover:bg-surface-muted/60 hover:text-foreground'
                    )
                  }
                >
                  <Icon className="h-4 w-4 shrink-0" />
                  <span>{item.label}</span>
                </NavLink>
              );
            })}
          </div>

          <div className="space-y-1">
            <p className="px-3 text-[11px] font-semibold uppercase tracking-wider text-muted-foreground">
              Collaboration Suite
            </p>
            {roadmapNav.map((item) => {
              const Icon = item.icon;
              return (
                <NavLink
                  key={item.to}
                  to={item.to}
                  className={({ isActive }) =>
                    cn(
                      'flex items-center justify-between rounded-lg px-3 py-2 text-sm font-medium transition-colors',
                      isActive
                        ? 'bg-surface-muted text-foreground'
                        : 'text-muted-foreground hover:bg-surface-muted/60 hover:text-foreground'
                    )
                  }
                >
                  <span className="flex items-center gap-2.5">
                    <Icon className="h-4 w-4 shrink-0" />
                    <span>{item.label}</span>
                  </span>
                  <Badge variant="roadmap" className="text-[10px] px-1.5 py-0">
                    {item.phase}
                  </Badge>
                </NavLink>
              );
            })}
          </div>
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
      </aside>

      <div className="flex-1 flex flex-col min-w-0">
        <header className="md:hidden h-14 px-4 border-b border-border bg-surface flex items-center justify-between">
          <Link to="/dashboard" className="flex items-center gap-2 font-semibold">
            <CheckSquare className="h-4 w-4 text-primary" />
            SubmitCheck
          </Link>
          <div className="flex items-center gap-1">
            <Button variant="ghost" size="icon" onClick={toggleTheme} aria-label="Toggle theme">
              {theme === 'dark' ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
            </Button>
            <Button variant="ghost" size="icon" onClick={handleLogout} aria-label="Sign out">
              <LogOut className="h-4 w-4" />
            </Button>
          </div>
        </header>

        <main className="flex-1 p-5 sm:p-8 max-w-7xl w-full mx-auto">{children}</main>
      </div>
    </div>
  );
}
