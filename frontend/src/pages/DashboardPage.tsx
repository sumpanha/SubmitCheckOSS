import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  ArrowRight,
  CalendarClock,
  FileCheck,
  FilePlus2,
  FileText,
  Kanban,
  ListTodo,
  Presentation,
  Trash2,
  Upload,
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
  const queryClient = useQueryClient();

  const { data, isLoading, error } = useQuery({
    queryKey: ['dashboard'],
    queryFn: () => api.getDashboard(),
  });

  const deleteMutation = useMutation({
    mutationFn: (id: string) => api.deleteAssignment(id),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['dashboard'] });
    },
  });

  return (
    <div className="space-y-8">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">
            Welcome back, {user?.fullName.split(' ')[0]}
          </h1>
          <p className="text-sm text-muted-foreground mt-1">
            Compare your assignment briefs against drafts and review evidence before submission.
          </p>
        </div>
        <Link to="/assignments/new">
          <Button>
            <Upload className="h-4 w-4" />
            New Assignment Check
          </Button>
        </Link>
      </div>

      {error && (
        <Alert variant="error">
          Could not load your dashboard right now. Ensure the backend API is running and refresh.
        </Alert>
      )}

      {/* 1-Click Quick Navigation */}
      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <Link
          to="/assignments"
          className="rounded-xl border border-border bg-surface p-4 hover:border-primary/60 transition-colors flex items-start gap-3"
        >
          <span className="h-9 w-9 rounded-lg bg-primary/10 text-primary flex items-center justify-center shrink-0">
            <FileCheck className="h-4 w-4" />
          </span>
          <div>
            <p className="text-sm font-semibold">File Checker</p>
            <p className="text-xs text-muted-foreground mt-0.5">Compare File A vs File B</p>
          </div>
        </Link>
        <Link
          to="/tasks?tab=board"
          className="rounded-xl border border-border bg-surface p-4 hover:border-primary/60 transition-colors flex items-start gap-3"
        >
          <span className="h-9 w-9 rounded-lg bg-primary/10 text-primary flex items-center justify-center shrink-0">
            <Kanban className="h-4 w-4" />
          </span>
          <div>
            <p className="text-sm font-semibold">Group Tasks</p>
            <p className="text-xs text-muted-foreground mt-0.5">Kanban &amp; fair task splits</p>
          </div>
        </Link>
        <Link
          to="/tasks?tab=my"
          className="rounded-xl border border-border bg-surface p-4 hover:border-primary/60 transition-colors flex items-start gap-3"
        >
          <span className="h-9 w-9 rounded-lg bg-primary/10 text-primary flex items-center justify-center shrink-0">
            <ListTodo className="h-4 w-4" />
          </span>
          <div>
            <p className="text-sm font-semibold">My Tasks &amp; Timer</p>
            <p className="text-xs text-muted-foreground mt-0.5">Personal checklist &amp; rehearsal</p>
          </div>
        </Link>
        <Link
          to="/presentations"
          className="rounded-xl border border-border bg-surface p-4 hover:border-primary/60 transition-colors flex items-start gap-3"
        >
          <span className="h-9 w-9 rounded-lg bg-primary/10 text-primary flex items-center justify-center shrink-0">
            <Presentation className="h-4 w-4" />
          </span>
          <div>
            <p className="text-sm font-semibold">Presentation Planner</p>
            <p className="text-xs text-muted-foreground mt-0.5">Auto-assign roles &amp; share plan</p>
          </div>
        </Link>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
        <Card>
          <CardHeader className="pb-2">
            <CardDescription>Total Assignments</CardDescription>
            <CardTitle className="text-3xl font-mono">
              {isLoading ? '—' : (data?.totalAssignments ?? 0)}
            </CardTitle>
          </CardHeader>
        </Card>
        <Card>
          <CardHeader className="pb-2">
            <CardDescription>Analyzed Submissions</CardDescription>
            <CardTitle className="text-3xl font-mono">
              {isLoading ? '—' : (data?.analyzedAssignments ?? 0)}
            </CardTitle>
          </CardHeader>
        </Card>
        <Card>
          <CardHeader className="pb-2">
            <CardDescription>Explainable Reports</CardDescription>
            <CardTitle className="text-3xl font-mono">
              {isLoading ? '—' : (data?.totalReports ?? 0)}
            </CardTitle>
          </CardHeader>
        </Card>
        <Card>
          <CardHeader className="pb-2">
            <CardDescription>Active Groups</CardDescription>
            <CardTitle className="text-3xl font-mono">
              {isLoading ? '—' : (data?.activeGroupCount ?? 0)}
            </CardTitle>
          </CardHeader>
        </Card>
        <Card>
          <CardHeader className="pb-2">
            <CardDescription>Open My Tasks</CardDescription>
            <CardTitle className="text-3xl font-mono">
              {isLoading ? '—' : (data?.openMyTasksCount ?? 0)}
            </CardTitle>
          </CardHeader>
        </Card>
      </div>

      <div className="grid gap-6 lg:grid-cols-3">
        <Card className="lg:col-span-2">
          <CardHeader className="flex flex-row items-center justify-between">
            <div>
              <CardTitle>Recent Assignments</CardTitle>
              <CardDescription>
                Open any assignment to upload files, review requirements, or inspect results.
              </CardDescription>
            </div>
            <Link to="/assignments/new">
              <Button variant="outline" size="sm">
                <FilePlus2 className="h-3.5 w-3.5" />
                Create
              </Button>
            </Link>
          </CardHeader>
          <CardContent>
            {isLoading ? (
              <p className="text-sm text-muted-foreground py-6">Loading assignments...</p>
            ) : !data || data.recentAssignments.length === 0 ? (
              <div className="rounded-lg border border-dashed border-border p-8 text-center space-y-3">
                <FileCheck className="h-8 w-8 mx-auto text-muted-foreground" />
                <p className="text-sm font-medium">No assignments yet</p>
                <p className="text-xs text-muted-foreground max-w-sm mx-auto">
                  Start by creating an assignment workspace, then upload File A (lecturer brief) and
                  File B (your completed draft).
                </p>
                <Link to="/assignments/new">
                  <Button size="sm">Create your first assignment</Button>
                </Link>
              </div>
            ) : (
              <div className="divide-y divide-border">
                {data.recentAssignments.map((a) => (
                  <div
                    key={a.id}
                    className="py-3.5 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
                  >
                    <div className="min-w-0">
                      <div className="flex items-center gap-2 flex-wrap">
                        <Link
                          to={`/assignments/${a.id}/upload`}
                          className="font-medium text-sm hover:underline truncate"
                        >
                          {a.title}
                        </Link>
                        {a.courseCode && (
                          <Badge variant="default" className="font-mono text-[11px]">
                            {a.courseCode}
                          </Badge>
                        )}
                        <Badge
                          variant={
                            a.status === 'ANALYZED'
                              ? 'met'
                              : a.status === 'REQUIREMENTS_REVIEW'
                                ? 'partial'
                                : 'default'
                          }
                        >
                          {a.status.replaceAll('_', ' ')}
                        </Badge>
                      </div>
                      <p className="text-xs text-muted-foreground mt-1">
                        Due: {formatDate(a.dueDate)} · Updated {formatDate(a.updatedAt)}
                      </p>
                    </div>
                    <div className="flex items-center gap-2 shrink-0">
                      <Link to={`/assignments/${a.id}/upload`}>
                        <Button variant="outline" size="sm">
                          Open
                          <ArrowRight className="h-3.5 w-3.5" />
                        </Button>
                      </Link>
                      <Button
                        variant="ghost"
                        size="icon"
                        aria-label={`Delete ${a.title}`}
                        onClick={() => {
                          if (window.confirm(`Permanently delete "${a.title}" and its files?`)) {
                            deleteMutation.mutate(a.id);
                          }
                        }}
                      >
                        <Trash2 className="h-4 w-4 text-muted-foreground hover:text-rose-600" />
                      </Button>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>

        <div className="space-y-6">
          <Card>
            <CardHeader>
              <CardTitle className="flex items-center gap-2">
                <CalendarClock className="h-4 w-4 text-primary" />
                Upcoming Deadlines
              </CardTitle>
            </CardHeader>
            <CardContent>
              {!data || data.upcomingDeadlines.length === 0 ? (
                <p className="text-xs text-muted-foreground">
                  No upcoming assignment deadlines set yet.
                </p>
              ) : (
                <ul className="space-y-3">
                  {data.upcomingDeadlines.map((a) => (
                    <li key={a.id} className="flex items-center justify-between gap-2 text-sm">
                      <Link
                        to={`/assignments/${a.id}/upload`}
                        className="truncate hover:underline font-medium"
                      >
                        {a.title}
                      </Link>
                      <span className="text-xs font-mono text-muted-foreground shrink-0">
                        {formatDate(a.dueDate)}
                      </span>
                    </li>
                  ))}
                </ul>
              )}
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle className="flex items-center gap-2">
                <FileText className="h-4 w-4 text-primary" />
                Recent Analysis Reports
              </CardTitle>
            </CardHeader>
            <CardContent>
              {!data || data.recentReports.length === 0 ? (
                <p className="text-xs text-muted-foreground">
                  Run your first comparison to generate an explainable report.
                </p>
              ) : (
                <ul className="space-y-3">
                  {data.recentReports.map((r) => (
                    <li key={r.id} className="space-y-1 border-b border-border last:border-0 pb-2.5 last:pb-0">
                      <Link
                        to={`/assignments/${r.assignmentId}/results/${r.id}`}
                        className="text-sm font-medium hover:underline block truncate"
                      >
                        {r.assignmentTitle}
                      </Link>
                      <div className="flex items-center gap-2 text-xs text-muted-foreground font-mono">
                        <span className="text-emerald-600 dark:text-emerald-400">{r.metCount} met</span>
                        <span>·</span>
                        <span className="text-amber-600 dark:text-amber-400">{r.partiallyMetCount} partial</span>
                        <span>·</span>
                        <span className="text-rose-600 dark:text-rose-400">{r.notMetCount} missing</span>
                      </div>
                    </li>
                  ))}
                </ul>
              )}
            </CardContent>
          </Card>
        </div>
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <Card>
          <CardHeader className="flex flex-row items-center justify-between">
            <div>
              <CardTitle>Active Group Projects</CardTitle>
              <CardDescription>Shared academic workspaces you belong to.</CardDescription>
            </div>
            <Link to="/groups">
              <Button variant="outline" size="sm">Manage Groups</Button>
            </Link>
          </CardHeader>
          <CardContent>
            {!data || data.activeGroups.length === 0 ? (
              <p className="text-xs text-muted-foreground">
                No active group projects yet. Create one in Group Workspaces.
              </p>
            ) : (
              <div className="divide-y divide-border">
                {data.activeGroups.map((g) => (
                  <div key={g.id} className="py-2.5 flex items-center justify-between gap-2 text-sm">
                    <Link to={`/tasks?groupId=${g.id}`} className="font-medium hover:underline truncate">
                      {g.name}
                    </Link>
                    <span className="text-xs font-mono text-muted-foreground shrink-0">
                      {g.members.length} members
                    </span>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>

        <Card>
          <CardHeader className="flex flex-row items-center justify-between">
            <div>
              <CardTitle>Tasks Assigned to Me</CardTitle>
              <CardDescription>Your personal deliverables and presentation prep.</CardDescription>
            </div>
            <Link to="/tasks?tab=my">
              <Button variant="outline" size="sm">Open My Tasks</Button>
            </Link>
          </CardHeader>
          <CardContent>
            {!data || data.myTasks.length === 0 ? (
              <p className="text-xs text-muted-foreground">
                No tasks assigned to you right now.
              </p>
            ) : (
              <div className="divide-y divide-border">
                {data.myTasks.map((t) => (
                  <div key={t.id} className="py-2.5 flex items-center justify-between gap-2 text-sm">
                    <span className="truncate font-medium">{t.title}</span>
                    <Badge variant={t.status === 'DONE' ? 'met' : 'default'} className="text-[11px] shrink-0">
                      {t.status.replaceAll('_', ' ')}
                    </Badge>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
