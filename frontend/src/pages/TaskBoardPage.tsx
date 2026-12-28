import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  CheckCircle2,
  Download,
  MessageSquare,
  Plus,
  Sparkles,
  Trash2,
} from 'lucide-react';
import { api, ApiError } from '@/lib/api';
import { formatDate } from '@/lib/utils';
import type { TaskDto, TaskPriority, TaskStatus } from '@/types/api';
import { RehearsalTimer } from '@/components/presentations/RehearsalTimer';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Input, Textarea } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Alert } from '@/components/ui/alert';

const COLUMNS: { status: TaskStatus; label: string }[] = [
  { status: 'TODO', label: 'To Do' },
  { status: 'IN_PROGRESS', label: 'In Progress' },
  { status: 'REVIEW', label: 'Review' },
  { status: 'DONE', label: 'Done' },
];

export function TaskBoardPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const queryClient = useQueryClient();

  const [tab, setTab] = useState<'board' | 'my'>(
    searchParams.get('tab') === 'my' ? 'my' : 'board'
  );

  useEffect(() => {
    setTab(searchParams.get('tab') === 'my' ? 'my' : 'board');
  }, [searchParams]);

  const switchTab = (next: 'board' | 'my') => {
    setTab(next);
    const params = new URLSearchParams(searchParams);
    params.set('tab', next);
    setSearchParams(params);
  };
  const [error, setError] = useState<string | null>(null);
  const [showAdd, setShowAdd] = useState(false);
  const [newTitle, setNewTitle] = useState('');
  const [newDesc, setNewDesc] = useState('');
  const [newPriority, setNewPriority] = useState<TaskPriority>('MEDIUM');
  const [newAssignee, setNewAssignee] = useState('');
  const [newHours, setNewHours] = useState('2');
  const [selectedTaskForComments, setSelectedTaskForComments] = useState<TaskDto | null>(null);
  const [commentText, setCommentText] = useState('');
  const [timerMinutes, setTimerMinutes] = useState(4);

  const { data: groups = [] } = useQuery({
    queryKey: ['groups'],
    queryFn: () => api.listGroups(),
  });

  const activeGroupId = searchParams.get('groupId') || groups[0]?.id || '';
  const activeGroup = groups.find((g) => g.id === activeGroupId) ?? null;

  const { data: groupTasks = [] } = useQuery({
    queryKey: ['group-tasks', activeGroupId],
    queryFn: () => api.listGroupTasks(activeGroupId),
    enabled: !!activeGroupId,
  });

  const { data: myTasks = [] } = useQuery({
    queryKey: ['my-tasks'],
    queryFn: () => api.listMyTasks(),
  });

  const { data: activity = [] } = useQuery({
    queryKey: ['group-activity', activeGroupId],
    queryFn: () => api.listGroupActivity(activeGroupId),
    enabled: !!activeGroupId,
  });

  const { data: comments = [] } = useQuery({
    queryKey: ['task-comments', activeGroupId, selectedTaskForComments?.id],
    queryFn: () => api.listTaskComments(activeGroupId, selectedTaskForComments!.id),
    enabled: !!activeGroupId && !!selectedTaskForComments,
  });

  const invalidateTasks = () => {
    void queryClient.invalidateQueries({ queryKey: ['group-tasks', activeGroupId] });
    void queryClient.invalidateQueries({ queryKey: ['group-activity', activeGroupId] });
    void queryClient.invalidateQueries({ queryKey: ['my-tasks'] });
    void queryClient.invalidateQueries({ queryKey: ['dashboard'] });
  };

  const createTaskMutation = useMutation({
    mutationFn: () =>
      api.createGroupTask(activeGroupId, {
        title: newTitle,
        description: newDesc || undefined,
        priority: newPriority,
        estimatedHours: Number(newHours) || 2,
        assigneeMemberId: newAssignee || null,
      }),
    onSuccess: () => {
      setNewTitle('');
      setNewDesc('');
      setShowAdd(false);
      invalidateTasks();
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Failed to create task.'),
  });

  const updateTaskMutation = useMutation({
    mutationFn: ({
      groupId,
      taskId,
      body,
    }: {
      groupId: string;
      taskId: string;
      body: Parameters<typeof api.updateGroupTask>[2];
    }) => api.updateGroupTask(groupId, taskId, body),
    onSuccess: invalidateTasks,
  });

  const approveTaskMutation = useMutation({
    mutationFn: (taskId: string) => api.approveTask(activeGroupId, taskId),
    onSuccess: invalidateTasks,
  });

  const deleteTaskMutation = useMutation({
    mutationFn: (taskId: string) => api.deleteGroupTask(activeGroupId, taskId),
    onSuccess: () => {
      setSelectedTaskForComments(null);
      invalidateTasks();
    },
  });

  const proposeMutation = useMutation({
    mutationFn: () => api.proposeTaskDistribution(activeGroupId),
    onSuccess: invalidateTasks,
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Proposal failed.'),
  });

  const addCommentMutation = useMutation({
    mutationFn: () =>
      api.addTaskComment(activeGroupId, selectedTaskForComments!.id, commentText),
    onSuccess: () => {
      setCommentText('');
      void queryClient.invalidateQueries({
        queryKey: ['task-comments', activeGroupId, selectedTaskForComments?.id],
      });
      void queryClient.invalidateQueries({ queryKey: ['group-activity', activeGroupId] });
    },
  });

  const completedCount = groupTasks.filter((t) => t.status === 'DONE').length;

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Task Board &amp; My Tasks</h1>
          <p className="text-sm text-muted-foreground mt-1">
            Coordinate group deliverables on Kanban, approve fair distributions, and rehearse your
            personal sections.
          </p>
        </div>

        <div className="flex items-center gap-2">
          <Button
            variant={tab === 'board' ? 'default' : 'outline'}
            size="sm"
            onClick={() => switchTab('board')}
          >
            Group Tasks
          </Button>
          <Button
            variant={tab === 'my' ? 'default' : 'outline'}
            size="sm"
            onClick={() => switchTab('my')}
          >
            My Tasks ({myTasks.length})
          </Button>
        </div>
      </div>

      {error && <Alert variant="error">{error}</Alert>}

      {tab === 'my' ? (
        <div className="grid gap-6 lg:grid-cols-12 items-start">
          <Card className="lg:col-span-7">
            <CardHeader>
              <CardTitle>Personal Responsibilities</CardTitle>
              <CardDescription>
                All tasks assigned to you across every active group workspace.
              </CardDescription>
            </CardHeader>
            <CardContent>
              {myTasks.length === 0 ? (
                <p className="text-sm text-muted-foreground py-6">
                  No tasks are assigned to you yet. Open Group Tasks to claim or propose work.
                </p>
              ) : (
                <div className="divide-y divide-border">
                  {myTasks.map((t) => (
                    <div
                      key={t.id}
                      className="py-3.5 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
                    >
                      <div className="space-y-1">
                        <div className="flex items-center gap-2 flex-wrap">
                          <span className="font-medium text-sm">{t.title}</span>
                          <Badge variant="default" className="text-[11px]">
                            {t.groupName}
                          </Badge>
                          <Badge
                            variant={
                              t.priority === 'HIGH'
                                ? 'notMet'
                                : t.priority === 'MEDIUM'
                                  ? 'partial'
                                  : 'default'
                            }
                          >
                            {t.priority}
                          </Badge>
                        </div>
                        <p className="text-xs text-muted-foreground font-mono">
                          ~{t.estimatedHours}h · Due {formatDate(t.dueDate)}
                        </p>
                      </div>
                      <select
                        aria-label={`Status for ${t.title}`}
                        value={t.status}
                        onChange={(e) =>
                          updateTaskMutation.mutate({
                            groupId: t.groupId,
                            taskId: t.id,
                            body: { status: e.target.value as TaskStatus },
                          })
                        }
                        className="h-9 rounded-lg border border-border bg-surface px-2.5 text-xs font-medium"
                      >
                        {COLUMNS.map((c) => (
                          <option key={c.status} value={c.status}>
                            {c.label}
                          </option>
                        ))}
                      </select>
                    </div>
                  ))}
                </div>
              )}
            </CardContent>
          </Card>

          <div className="lg:col-span-5 space-y-4">
            <Card>
              <CardHeader className="pb-3">
                <CardTitle>Personal Rehearsal Timer</CardTitle>
                <CardDescription>
                  Practice your assigned speaking segment and check your pacing before class.
                </CardDescription>
              </CardHeader>
              <CardContent className="space-y-3">
                <div className="flex items-center gap-2 text-xs">
                  <span className="text-muted-foreground">Target duration (minutes):</span>
                  {[2, 3, 4, 5, 8].map((m) => (
                    <Button
                      key={m}
                      size="sm"
                      variant={timerMinutes === m ? 'default' : 'outline'}
                      onClick={() => setTimerMinutes(m)}
                    >
                      {m}m
                    </Button>
                  ))}
                </div>
                <RehearsalTimer
                  label={`Personal Rehearsal (${timerMinutes} min target)`}
                  targetSeconds={timerMinutes * 60}
                />
              </CardContent>
            </Card>
          </div>
        </div>
      ) : groups.length === 0 ? (
        <Alert variant="info">
          Create a group workspace first to manage group tasks.{' '}
          <Link to="/groups" className="font-medium underline">
            Go to Group Workspaces
          </Link>
        </Alert>
      ) : (
        <div className="space-y-5">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-3 flex-wrap">
              <select
                aria-label="Select group workspace"
                value={activeGroupId}
                onChange={(e) => setSearchParams({ groupId: e.target.value })}
                className="h-10 rounded-lg border border-border bg-surface px-3 text-sm font-medium"
              >
                {groups.map((g) => (
                  <option key={g.id} value={g.id}>
                    {g.name}
                  </option>
                ))}
              </select>
              <span className="text-xs font-mono text-muted-foreground">
                {completedCount}/{groupTasks.length} completed
              </span>
            </div>

            <div className="flex flex-wrap items-center gap-2">
              <Button
                variant="secondary"
                size="sm"
                onClick={() => proposeMutation.mutate()}
                disabled={proposeMutation.isPending}
              >
                <Sparkles className="h-3.5 w-3.5" />
                Propose Fair Distribution
              </Button>
              <Button
                variant="outline"
                size="sm"
                onClick={() => api.downloadGroupSharePlan(activeGroupId)}
              >
                <Download className="h-3.5 w-3.5" />
                Share Plan
              </Button>
              <Button size="sm" onClick={() => setShowAdd((s) => !s)}>
                <Plus className="h-3.5 w-3.5" />
                Add Task
              </Button>
            </div>
          </div>

          {showAdd && activeGroup && (
            <Card>
              <CardContent className="pt-5 space-y-3">
                <div className="grid gap-3 sm:grid-cols-2">
                  <Input
                    placeholder="Task title (e.g., Draft Methodology Section)"
                    value={newTitle}
                    onChange={(e) => setNewTitle(e.target.value)}
                  />
                  <select
                    aria-label="Task assignee"
                    value={newAssignee}
                    onChange={(e) => setNewAssignee(e.target.value)}
                    className="h-10 rounded-lg border border-border bg-surface px-3 text-sm"
                  >
                    <option value="">Unassigned</option>
                    {activeGroup.members.map((m) => (
                      <option key={m.id} value={m.id}>
                        {m.memberName}
                      </option>
                    ))}
                  </select>
                </div>
                <Textarea
                  placeholder="Task details and acceptance criteria..."
                  value={newDesc}
                  onChange={(e) => setNewDesc(e.target.value)}
                />
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <select
                      aria-label="Task priority"
                      value={newPriority}
                      onChange={(e) => setNewPriority(e.target.value as TaskPriority)}
                      className="h-9 rounded-lg border border-border bg-surface px-2.5 text-xs"
                    >
                      <option value="HIGH">High priority</option>
                      <option value="MEDIUM">Medium priority</option>
                      <option value="LOW">Low priority</option>
                    </select>
                    <Input
                      type="number"
                      step="0.5"
                      min="0.5"
                      max="40"
                      value={newHours}
                      onChange={(e) => setNewHours(e.target.value)}
                      className="w-24 h-9 text-xs"
                      aria-label="Estimated hours"
                    />
                    <span className="text-xs text-muted-foreground">hours</span>
                  </div>
                  <div className="flex gap-2">
                    <Button variant="outline" size="sm" onClick={() => setShowAdd(false)}>
                      Cancel
                    </Button>
                    <Button
                      size="sm"
                      disabled={!newTitle.trim() || createTaskMutation.isPending}
                      onClick={() => createTaskMutation.mutate()}
                    >
                      Create Task
                    </Button>
                  </div>
                </div>
              </CardContent>
            </Card>
          )}

          {/* Kanban Board */}
          <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
            {COLUMNS.map((col) => {
              const colTasks = groupTasks.filter((t) => t.status === col.status);
              return (
                <div
                  key={col.status}
                  className="rounded-xl border border-border bg-surface-muted/40 p-3 space-y-3 min-h-[280px]"
                >
                  <div className="flex items-center justify-between px-1">
                    <h2 className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
                      {col.label}
                    </h2>
                    <Badge variant="default" className="font-mono">
                      {colTasks.length}
                    </Badge>
                  </div>

                  <div className="space-y-2.5">
                    {colTasks.map((task) => (
                      <div
                        key={task.id}
                        className="rounded-lg border border-border bg-surface p-3 space-y-2 shadow-xs"
                      >
                        <div className="flex items-start justify-between gap-2">
                          <p className="text-sm font-medium leading-snug">{task.title}</p>
                          <Button
                            variant="ghost"
                            size="icon"
                            className="h-6 w-6 shrink-0"
                            aria-label={`Delete ${task.title}`}
                            onClick={() => deleteTaskMutation.mutate(task.id)}
                          >
                            <Trash2 className="h-3.5 w-3.5 text-muted-foreground hover:text-rose-600" />
                          </Button>
                        </div>

                        <div className="flex items-center gap-1.5 flex-wrap">
                          <Badge
                            variant={
                              task.priority === 'HIGH'
                                ? 'notMet'
                                : task.priority === 'MEDIUM'
                                  ? 'partial'
                                  : 'default'
                            }
                            className="text-[10px]"
                          >
                            {task.priority}
                          </Badge>
                          <span className="text-[11px] font-mono text-muted-foreground">
                            {task.estimatedHours}h
                          </span>
                          {!task.approved && (
                            <Badge variant="manual" className="text-[10px]">
                              Proposed
                            </Badge>
                          )}
                        </div>

                        {activeGroup && (
                          <div className="grid gap-1.5 pt-1">
                            <select
                              aria-label={`Assignee for ${task.title}`}
                              value={task.assigneeMemberId ?? ''}
                              onChange={(e) =>
                                updateTaskMutation.mutate({
                                  groupId: activeGroupId,
                                  taskId: task.id,
                                  body: e.target.value
                                    ? { assigneeMemberId: e.target.value }
                                    : { clearAssignee: true },
                                })
                              }
                              className="h-8 rounded-md border border-border bg-surface px-2 text-xs"
                            >
                              <option value="">Unassigned</option>
                              {activeGroup.members.map((m) => (
                                <option key={m.id} value={m.id}>
                                  {m.memberName}
                                </option>
                              ))}
                            </select>

                            <select
                              aria-label={`Column for ${task.title}`}
                              value={task.status}
                              onChange={(e) =>
                                updateTaskMutation.mutate({
                                  groupId: activeGroupId,
                                  taskId: task.id,
                                  body: { status: e.target.value as TaskStatus },
                                })
                              }
                              className="h-8 rounded-md border border-border bg-surface px-2 text-xs"
                            >
                              {COLUMNS.map((c) => (
                                <option key={c.status} value={c.status}>
                                  {c.label}
                                </option>
                              ))}
                            </select>
                          </div>
                        )}

                        <div className="flex items-center justify-between pt-1">
                          <Button
                            variant="ghost"
                            size="sm"
                            className="h-7 px-2 text-xs"
                            onClick={() => setSelectedTaskForComments(task)}
                          >
                            <MessageSquare className="h-3 w-3" />
                            Comments
                          </Button>
                          {!task.approved && (
                            <Button
                              variant="outline"
                              size="sm"
                              className="h-7 px-2 text-xs"
                              onClick={() => approveTaskMutation.mutate(task.id)}
                            >
                              <CheckCircle2 className="h-3 w-3 text-emerald-600" />
                              Approve
                            </Button>
                          )}
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              );
            })}
          </div>

          <div className="grid gap-6 lg:grid-cols-2">
            {selectedTaskForComments && (
              <Card>
                <CardHeader className="pb-3">
                  <CardTitle className="text-sm">
                    Comments · {selectedTaskForComments.title}
                  </CardTitle>
                </CardHeader>
                <CardContent className="space-y-3">
                  {comments.length === 0 ? (
                    <p className="text-xs text-muted-foreground">No comments yet.</p>
                  ) : (
                    <div className="space-y-2 max-h-48 overflow-y-auto">
                      {comments.map((c) => (
                        <div key={c.id} className="rounded-lg border border-border p-2.5 text-xs">
                          <div className="flex justify-between font-medium">
                            <span>{c.authorName}</span>
                            <span className="text-muted-foreground">{formatDate(c.createdAt)}</span>
                          </div>
                          <p className="mt-1 text-muted-foreground">{c.body}</p>
                        </div>
                      ))}
                    </div>
                  )}
                  <div className="flex gap-2">
                    <Input
                      placeholder="Write a comment..."
                      value={commentText}
                      onChange={(e) => setCommentText(e.target.value)}
                    />
                    <Button
                      size="sm"
                      disabled={!commentText.trim() || addCommentMutation.isPending}
                      onClick={() => addCommentMutation.mutate()}
                    >
                      Post
                    </Button>
                  </div>
                </CardContent>
              </Card>
            )}

            <Card>
              <CardHeader className="pb-3">
                <CardTitle className="text-sm">Group Activity History</CardTitle>
              </CardHeader>
              <CardContent>
                {activity.length === 0 ? (
                  <p className="text-xs text-muted-foreground">No recorded activity yet.</p>
                ) : (
                  <ul className="space-y-2 text-xs max-h-48 overflow-y-auto">
                    {activity.map((a) => (
                      <li key={a.id} className="flex justify-between gap-2 border-b border-border last:border-0 pb-1.5">
                        <span>
                          <strong>{a.actorName}</strong> — {a.actionSummary}
                        </span>
                        <span className="text-muted-foreground font-mono shrink-0">
                          {formatDate(a.createdAt)}
                        </span>
                      </li>
                    ))}
                  </ul>
                )}
              </CardContent>
            </Card>
          </div>
        </div>
      )}
    </div>
  );
}
