import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import {
  ArrowRight,
  FileCheck2,
  FileText,
  ListTodo,
  Users,
} from 'lucide-react';
import { api } from '@/lib/api';
import { useAuth } from '@/context/AuthContext';
import { formatDate } from '@/lib/utils';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { Alert } from '@/components/ui/alert';

export function DashboardPage() {
  const { user } = useAuth();

  const { data, isLoading, error } = useQuery({
    queryKey: ['dashboard'],
    queryFn: () => api.getDashboard(),
  });

  return (
    <div className="space-y-8">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">
          Hi, {user?.fullName.split(' ')[0]}
        </h1>
        <p className="text-sm text-muted-foreground mt-1">
          What do you want to work on right now?
        </p>
      </div>

      {error && (
        <Alert variant="error">
          Could not connect to the SubmitCheck backend. Start the backend server and refresh.
        </Alert>
      )}

      {/* Clear 2-Card Primary Launchpad */}
      <div className="grid gap-4 md:grid-cols-2">
        <Link to="/check" className="group">
          <Card className="h-full border-primary/30 group-hover:border-primary transition-colors">
            <CardHeader className="space-y-2">
              <div className="h-10 w-10 rounded-xl bg-primary text-primary-foreground flex items-center justify-center">
                <FileCheck2 className="h-5 w-5" />
              </div>
              <CardTitle className="text-lg flex items-center justify-between">
                <span>Check an Assignment (File A vs File B)</span>
                <ArrowRight className="h-4 w-4 text-muted-foreground group-hover:text-primary group-hover:translate-x-0.5 transition-all" />
              </CardTitle>
              <CardDescription>
                Drop your lecturer&apos;s brief and your draft in one place to compare requirements,
                check APA/MLA/IEEE/Harvard citations, and run authorized similarity checks.
              </CardDescription>
            </CardHeader>
          </Card>
        </Link>

        <Link to="/workspace" className="group">
          <Card className="h-full group-hover:border-primary transition-colors">
            <CardHeader className="space-y-2">
              <div className="h-10 w-10 rounded-xl bg-emerald-600 text-white flex items-center justify-center">
                <Users className="h-5 w-5" />
              </div>
              <CardTitle className="text-lg flex items-center justify-between">
                <span>Group Tasks &amp; Presentation Planner</span>
                <ArrowRight className="h-4 w-4 text-muted-foreground group-hover:text-primary group-hover:translate-x-0.5 transition-all" />
              </CardTitle>
              <CardDescription>
                Manage your Kanban board, auto-split tasks fairly, auto-assign presentation speaking
                roles with a rehearsal timer, and export Share Plans.
              </CardDescription>
            </CardHeader>
          </Card>
        </Link>
      </div>

      {/* Compact Recent Work */}
      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader className="flex flex-row items-center justify-between pb-3">
            <div>
              <CardTitle className="text-base flex items-center gap-2">
                <FileText className="h-4 w-4 text-primary" />
                Recent File Checks
              </CardTitle>
              <CardDescription>Jump right back into any assignment check.</CardDescription>
            </div>
            <Link to="/check">
              <Button variant="ghost" size="sm">
                New Check
              </Button>
            </Link>
          </CardHeader>
          <CardContent>
            {isLoading ? (
              <p className="text-sm text-muted-foreground py-4">Loading...</p>
            ) : !data || data.recentAssignments.length === 0 ? (
              <p className="text-sm text-muted-foreground py-4">
                No checks yet. Click <strong>Check an Assignment</strong> above to start.
              </p>
            ) : (
              <div className="divide-y divide-border">
                {data.recentAssignments.slice(0, 5).map((a) => (
                  <Link
                    key={a.id}
                    to={`/check/${a.id}`}
                    className="py-3 flex items-center justify-between gap-3 hover:bg-surface-muted/40 -mx-2 px-2 rounded-lg transition-colors"
                  >
                    <div className="min-w-0">
                      <p className="text-sm font-medium truncate">{a.title}</p>
                      <p className="text-xs text-muted-foreground">
                        Updated {formatDate(a.updatedAt)}
                      </p>
                    </div>
                    <Badge
                      variant={a.status === 'ANALYZED' ? 'met' : 'default'}
                      className="shrink-0 text-[11px]"
                    >
                      {a.status.replaceAll('_', ' ')}
                    </Badge>
                  </Link>
                ))}
              </div>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex flex-row items-center justify-between pb-3">
            <div>
              <CardTitle className="text-base flex items-center gap-2">
                <ListTodo className="h-4 w-4 text-primary" />
                My Tasks &amp; Groups
              </CardTitle>
              <CardDescription>Your personal responsibilities and active teams.</CardDescription>
            </div>
            <Link to="/my-tasks">
              <Button variant="ghost" size="sm">
                Open Timer
              </Button>
            </Link>
          </CardHeader>
          <CardContent>
            {isLoading ? (
              <p className="text-sm text-muted-foreground py-4">Loading...</p>
            ) : !data || (data.myTasks.length === 0 && data.activeGroups.length === 0) ? (
              <p className="text-sm text-muted-foreground py-4">
                No group tasks yet. Open <strong>Group Tasks &amp; Presentation Planner</strong>{' '}
                above to create a team.
              </p>
            ) : (
              <div className="divide-y divide-border">
                {data.myTasks.slice(0, 5).map((t) => (
                  <Link
                    key={t.id}
                    to="/my-tasks"
                    className="py-3 flex items-center justify-between gap-3 hover:bg-surface-muted/40 -mx-2 px-2 rounded-lg transition-colors"
                  >
                    <div className="min-w-0">
                      <p className="text-sm font-medium truncate">{t.title}</p>
                      <p className="text-xs text-muted-foreground">{t.groupName}</p>
                    </div>
                    <Badge
                      variant={t.status === 'DONE' ? 'met' : 'default'}
                      className="shrink-0 text-[11px]"
                    >
                      {t.status.replaceAll('_', ' ')}
                    </Badge>
                  </Link>
                ))}
              </div>
            )}
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
