import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  CheckCircle2,
  CheckSquare,
  Download,
  Kanban,
  Plus,
  Presentation,
  Sparkles,
  Timer,
  Trash2,
  UserPlus,
  Users,
} from 'lucide-react';
import { api, ApiError } from '@/lib/api';
import { formatDate } from '@/lib/utils';
import type { GroupRole, PresentationSegmentDto, TaskPriority, TaskStatus } from '@/types/api';
import { RehearsalTimer } from '@/components/presentations/RehearsalTimer';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Input, Label } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Alert } from '@/components/ui/alert';

type HubTab = 'tasks' | 'presentation' | 'team';

const COLUMNS: { status: TaskStatus; label: string }[] = [
  { status: 'TODO', label: 'To Do' },
  { status: 'IN_PROGRESS', label: 'In Progress' },
  { status: 'REVIEW', label: 'Review' },
  { status: 'DONE', label: 'Done' },
];

export function UnifiedGroupHubPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const queryClient = useQueryClient();

  const initialTab = (searchParams.get('tab') as HubTab) || 'tasks';
  const [tab, setTab] = useState<HubTab>(
    initialTab === 'presentation' || initialTab === 'team' ? initialTab : 'tasks'
  );

  const [showCreateGroup, setShowCreateGroup] = useState(false);
  const [groupName, setGroupName] = useState('');
  const [courseCode, setCourseCode] = useState('');
  const [linkedAssignmentId, setLinkedAssignmentId] = useState('');
  const [quickTeammates, setQuickTeammates] = useState('');

  // Quick add task
  const [newTaskTitle, setNewTaskTitle] = useState('');
  const [newTaskAssignee, setNewTaskAssignee] = useState('');
  const [newTaskPriority, setNewTaskPriority] = useState<TaskPriority>('MEDIUM');

  // Add member
  const [memberName, setMemberName] = useState('');
  const [memberEmail, setMemberEmail] = useState('');
  const [memberFocus, setMemberFocus] = useState('');
  const [memberHours, setMemberHours] = useState('6');

  // Presentation
  const [durationMinutes, setDurationMinutes] = useState('12');
  const [activeRehearsalSeg, setActiveRehearsalSeg] = useState<PresentationSegmentDto | null>(null);
  const [checkedItems, setCheckedItems] = useState<Record<number, boolean>>({});

  const [error, setError] = useState<string | null>(null);

  const { data: groups = [], isLoading } = useQuery({
    queryKey: ['groups'],
    queryFn: () => api.listGroups(),
  });

  const { data: assignments = [] } = useQuery({
    queryKey: ['assignments'],
    queryFn: () => api.listAssignments(),
  });

  const activeGroupId = searchParams.get('groupId') || groups[0]?.id || '';
  const activeGroup = groups.find((g) => g.id === activeGroupId) ?? null;

  const { data: tasks = [] } = useQuery({
    queryKey: ['group-tasks', activeGroupId],
    queryFn: () => api.listGroupTasks(activeGroupId),
    enabled: !!activeGroupId,
  });

  const { data: plans = [] } = useQuery({
    queryKey: ['presentations', activeGroupId],
    queryFn: () => api.listPresentations(activeGroupId),
    enabled: !!activeGroupId,
  });

  const activePlan = plans[0] ?? null;

  const createGroupMutation = useMutation({
    mutationFn: async () => {
      const created = await api.createGroup({
        name: groupName.trim(),
        courseCode: courseCode.trim() || undefined,
        assignmentId: linkedAssignmentId || null,
      });

      // Optionally add quick teammates entered as "Name <email>" or "Name"
      const extraLines = quickTeammates
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean);
      for (let i = 0; i < extraLines.length; i++) {
        const entry = extraLines[i];
        const emailMatch = entry.match(/([^\s<>]+@[^\s<>]+)/);
        const email = emailMatch
          ? emailMatch[1]
          : `${entry.toLowerCase().replace(/[^a-z0-9]+/g, '.')}.${i + 1}@team.local`;
        const cleanName = entry.replace(/<[^>]+>/g, '').replace(email, '').trim() || `Member ${i + 2}`;
        try {
          await api.addGroupMember(created.id, {
            memberName: cleanName,
            memberEmail: email,
            role: 'MEMBER' as GroupRole,
            availabilityHours: 6,
          });
        } catch {
          // ignore duplicate email
        }
      }
      return created;
    },
    onSuccess: (created) => {
      setError(null);
      setGroupName('');
      setCourseCode('');
      setLinkedAssignmentId('');
      setQuickTeammates('');
      setShowCreateGroup(false);
      setSearchParams({ groupId: created.id, tab });
      void queryClient.invalidateQueries({ queryKey: ['groups'] });
      void queryClient.invalidateQueries({ queryKey: ['dashboard'] });
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Could not create group.'),
  });

  const invalidateTasks = () => {
    void queryClient.invalidateQueries({ queryKey: ['group-tasks', activeGroupId] });
    void queryClient.invalidateQueries({ queryKey: ['my-tasks'] });
    void queryClient.invalidateQueries({ queryKey: ['dashboard'] });
  };

  const addTaskMutation = useMutation({
    mutationFn: () =>
      api.createGroupTask(activeGroupId, {
        title: newTaskTitle.trim(),
        priority: newTaskPriority,
        assigneeMemberId: newTaskAssignee || null,
      }),
    onSuccess: () => {
      setNewTaskTitle('');
      invalidateTasks();
    },
  });

  const updateTaskMutation = useMutation({
    mutationFn: ({
      taskId,
      body,
    }: {
      taskId: string;
      body: Parameters<typeof api.updateGroupTask>[2];
    }) => api.updateGroupTask(activeGroupId, taskId, body),
    onSuccess: invalidateTasks,
  });

  const deleteTaskMutation = useMutation({
    mutationFn: (taskId: string) => api.deleteGroupTask(activeGroupId, taskId),
    onSuccess: invalidateTasks,
  });

  const proposeTasksMutation = useMutation({
    mutationFn: () => api.proposeTaskDistribution(activeGroupId),
    onSuccess: invalidateTasks,
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Could not propose tasks.'),
  });

  const approveTaskMutation = useMutation({
    mutationFn: (taskId: string) => api.approveTask(activeGroupId, taskId),
    onSuccess: invalidateTasks,
  });

  const addMemberMutation = useMutation({
    mutationFn: () =>
      api.addGroupMember(activeGroupId, {
        memberName: memberName.trim(),
        memberEmail: memberEmail.trim(),
        role: 'MEMBER',
        preferredFocus: memberFocus.trim() || undefined,
        availabilityHours: Number(memberHours) || 6,
      }),
    onSuccess: () => {
      setMemberName('');
      setMemberEmail('');
      setMemberFocus('');
      void queryClient.invalidateQueries({ queryKey: ['groups'] });
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Could not add member.'),
  });

  const removeMemberMutation = useMutation({
    mutationFn: (memberId: string) => api.removeGroupMember(activeGroupId, memberId),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['groups'] }),
  });

  const generatePresentationMutation = useMutation({
    mutationFn: () =>
      api.generatePresentation(activeGroupId, {
        totalDurationMinutes: Number(durationMinutes) || 12,
      }),
    onSuccess: (created) => {
      setError(null);
      setActiveRehearsalSeg(created.segments[0] ?? null);
      void queryClient.invalidateQueries({ queryKey: ['presentations', activeGroupId] });
    },
    onError: (err) =>
      setError(err instanceof ApiError ? err.message : 'Could not generate presentation.'),
  });

  const updateSegmentMutation = useMutation({
    mutationFn: ({
      planId,
      segmentId,
      body,
    }: {
      planId: string;
      segmentId: string;
      body: Parameters<typeof api.updatePresentationSegment>[2];
    }) => api.updatePresentationSegment(planId, segmentId, body),
    onSuccess: () =>
      void queryClient.invalidateQueries({ queryKey: ['presentations', activeGroupId] }),
  });

  const formatTime = (sec: number) => {
    const m = Math.floor(sec / 60);
    const s = sec % 60;
    return s === 0 ? `${m} min` : `${m}m ${s}s`;
  };

  return (
    <div className="space-y-5">
      {/* Unified Header */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-3 pb-3 border-b border-border">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">
            {activeGroup ? activeGroup.name : 'Group & Presentations'}
          </h1>
          <p className="text-sm text-muted-foreground">
            Manage tasks, auto-assign presentation roles, and export your team plan in one workspace.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {groups.length > 0 && (
            <select
              aria-label="Select group project"
              value={activeGroupId}
              onChange={(e) => setSearchParams({ groupId: e.target.value, tab })}
              className="h-9 rounded-lg border border-border bg-surface px-3 text-sm"
            >
              {groups.map((g) => (
                <option key={g.id} value={g.id}>
                  {g.name} ({g.members.length})
                </option>
              ))}
            </select>
          )}
          <Button variant="outline" size="sm" onClick={() => setShowCreateGroup((v) => !v)}>
            <Plus className="h-3.5 w-3.5" />
            New Group
          </Button>
          {activeGroup && (
            <Button
              variant="outline"
              size="sm"
              onClick={() => api.downloadGroupSharePlan(activeGroup.id)}
            >
              <Download className="h-3.5 w-3.5" />
              Share Plan (.md)
            </Button>
          )}
        </div>
      </div>

      {error && <Alert variant="error">{error}</Alert>}

      {/* Inline Quick Create Group (shown automatically when user has no groups yet — zero dead ends!) */}
      {(showCreateGroup || (!isLoading && groups.length === 0)) && (
        <Card className="border-primary/30">
          <CardHeader className="pb-3">
            <CardTitle className="text-base">Create a Group Project</CardTitle>
            <CardDescription>
              Add teammates right away so you can auto-assign tasks and presentation roles in one
              click.
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-3">
            <div className="grid gap-3 sm:grid-cols-2">
              <div className="space-y-1">
                <Label htmlFor="hub-group-name">Project name</Label>
                <Input
                  id="hub-group-name"
                  placeholder="e.g., Software Engineering Final Project"
                  value={groupName}
                  onChange={(e) => setGroupName(e.target.value)}
                />
              </div>
              <div className="space-y-1">
                <Label htmlFor="hub-group-assign">Link a File Check (optional)</Label>
                <select
                  id="hub-group-assign"
                  value={linkedAssignmentId}
                  onChange={(e) => setLinkedAssignmentId(e.target.value)}
                  className="flex h-10 w-full rounded-lg border border-border bg-surface px-3 text-sm"
                >
                  <option value="">None (can link later)</option>
                  {assignments.map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.title}
                    </option>
                  ))}
                </select>
              </div>
            </div>
            <div className="grid gap-3 sm:grid-cols-2">
              <div className="space-y-1">
                <Label htmlFor="hub-teammates">Teammates (optional, comma-separated)</Label>
                <Input
                  id="hub-teammates"
                  placeholder="e.g., Maya <maya@uni.edu>, Sam <sam@uni.edu>"
                  value={quickTeammates}
                  onChange={(e) => setQuickTeammates(e.target.value)}
                />
              </div>
              <div className="space-y-1">
                <Label htmlFor="hub-course">Course code (optional)</Label>
                <Input
                  id="hub-course"
                  placeholder="e.g., SE401"
                  value={courseCode}
                  onChange={(e) => setCourseCode(e.target.value)}
                />
              </div>
            </div>
            <div className="flex justify-end gap-2">
              {groups.length > 0 && (
                <Button variant="outline" size="sm" onClick={() => setShowCreateGroup(false)}>
                  Cancel
                </Button>
              )}
              <Button
                disabled={groupName.trim().length < 2 || createGroupMutation.isPending}
                onClick={() => createGroupMutation.mutate()}
              >
                {createGroupMutation.isPending ? 'Creating...' : 'Create Group Workspace'}
              </Button>
            </div>
          </CardContent>
        </Card>
      )}

      {/* 3 Clean Workspace Tabs */}
      {activeGroup && (
        <>
          <div className="flex flex-wrap gap-1.5 border-b border-border pb-3" role="tablist">
            {(
              [
                { id: 'tasks', label: `Tasks (${tasks.length})`, icon: Kanban },
                { id: 'presentation', label: 'Presentation Auto-Assign', icon: Presentation },
                { id: 'team', label: `Team & Share Plan (${activeGroup.members.length})`, icon: Users },
              ] as const
            ).map((t) => {
              const Icon = t.icon;
              return (
                <Button
                  key={t.id}
                  size="sm"
                  variant={tab === t.id ? 'default' : 'ghost'}
                  onClick={() => {
                    setTab(t.id);
                    setSearchParams({ groupId: activeGroup.id, tab: t.id });
                  }}
                >
                  <Icon className="h-3.5 w-3.5" />
                  {t.label}
                </Button>
              );
            })}
          </div>

          {/* TAB 1: KANBAN TASKS */}
          {tab === 'tasks' && (
            <div className="space-y-4">
              <div className="flex flex-col sm:flex-row gap-2">
                <Input
                  placeholder="Quick add a task..."
                  value={newTaskTitle}
                  onChange={(e) => setNewTaskTitle(e.target.value)}
                  className="flex-1"
                />
                <select
                  value={newTaskAssignee}
                  onChange={(e) => setNewTaskAssignee(e.target.value)}
                  className="h-10 rounded-lg border border-border bg-surface px-2.5 text-sm"
                >
                  <option value="">Unassigned</option>
                  {activeGroup.members.map((m) => (
                    <option key={m.id} value={m.id}>
                      {m.memberName}
                    </option>
                  ))}
                </select>
                <select
                  value={newTaskPriority}
                  onChange={(e) => setNewTaskPriority(e.target.value as TaskPriority)}
                  className="h-10 rounded-lg border border-border bg-surface px-2.5 text-sm"
                >
                  <option value="HIGH">High</option>
                  <option value="MEDIUM">Medium</option>
                  <option value="LOW">Low</option>
                </select>
                <Button
                  disabled={!newTaskTitle.trim() || addTaskMutation.isPending}
                  onClick={() => addTaskMutation.mutate()}
                >
                  <Plus className="h-4 w-4" /> Add
                </Button>
                <Button
                  variant="secondary"
                  onClick={() => proposeTasksMutation.mutate()}
                  disabled={proposeTasksMutation.isPending}
                >
                  <Sparkles className="h-4 w-4" /> Auto-Split Tasks
                </Button>
              </div>

              <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
                {COLUMNS.map((col) => {
                  const colTasks = tasks.filter((t) => t.status === col.status);
                  return (
                    <div
                      key={col.status}
                      className="rounded-xl border border-border bg-surface-muted/40 p-3 space-y-2.5 min-h-[260px]"
                    >
                      <div className="flex items-center justify-between px-1">
                        <span className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
                          {col.label}
                        </span>
                        <Badge variant="default" className="font-mono">
                          {colTasks.length}
                        </Badge>
                      </div>
                      {colTasks.map((task) => (
                        <div
                          key={task.id}
                          className="rounded-lg border border-border bg-surface p-3 space-y-2"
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
                            {!task.approved && (
                              <Button
                                variant="outline"
                                size="sm"
                                className="h-6 px-2 text-[10px]"
                                onClick={() => approveTaskMutation.mutate(task.id)}
                              >
                                <CheckCircle2 className="h-3 w-3 text-emerald-600" /> Approve
                              </Button>
                            )}
                          </div>
                          <div className="grid gap-1.5">
                            <select
                              value={task.assigneeMemberId ?? ''}
                              onChange={(e) =>
                                updateTaskMutation.mutate({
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
                              value={task.status}
                              onChange={(e) =>
                                updateTaskMutation.mutate({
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
                        </div>
                      ))}
                    </div>
                  );
                })}
              </div>
            </div>
          )}

          {/* TAB 2: PRESENTATION AUTO-ASSIGN */}
          {tab === 'presentation' && (
            <div className="space-y-4">
              <Card>
                <CardContent className="pt-5 flex flex-wrap items-end justify-between gap-3">
                  <div className="flex flex-wrap items-end gap-3">
                    <div className="space-y-1">
                      <Label htmlFor="hub-pres-min">Total Duration (minutes)</Label>
                      <Input
                        id="hub-pres-min"
                        type="number"
                        min={3}
                        max={90}
                        value={durationMinutes}
                        onChange={(e) => setDurationMinutes(e.target.value)}
                        className="w-36"
                      />
                    </div>
                    <Button
                      onClick={() => generatePresentationMutation.mutate()}
                      disabled={generatePresentationMutation.isPending}
                    >
                      <Sparkles className="h-4 w-4" />
                      {generatePresentationMutation.isPending
                        ? 'Assigning...'
                        : 'Auto-Assign Presentation Roles'}
                    </Button>
                  </div>
                  {activePlan && (
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => api.downloadPresentationPlan(activePlan.id, 'markdown')}
                    >
                      <Download className="h-3.5 w-3.5" />
                      Export Plan (.md)
                    </Button>
                  )}
                </CardContent>
              </Card>

              {activePlan && (
                <div className="grid gap-5 lg:grid-cols-12 items-start">
                  <div className="lg:col-span-8 space-y-3">
                    {activePlan.segments.map((seg) => (
                      <Card key={seg.id}>
                        <CardHeader className="pb-2">
                          <div className="flex items-center justify-between gap-2 flex-wrap">
                            <CardTitle className="text-base">
                              {seg.speakerName} — {seg.sectionTitle}
                            </CardTitle>
                            <div className="flex items-center gap-2">
                              <Badge variant="roadmap" className="font-mono">
                                {formatTime(seg.allocatedSeconds)}
                              </Badge>
                              <Button
                                variant="outline"
                                size="sm"
                                onClick={() => setActiveRehearsalSeg(seg)}
                              >
                                <Timer className="h-3.5 w-3.5" /> Rehearse
                              </Button>
                            </div>
                          </div>
                        </CardHeader>
                        <CardContent className="space-y-2.5 text-xs">
                          <p className="rounded-lg bg-surface-muted/60 border border-border p-3 whitespace-pre-line leading-relaxed">
                            {seg.speakingNotes}
                          </p>
                          {seg.transitionCue && (
                            <p className="italic text-muted-foreground">{seg.transitionCue}</p>
                          )}
                          <div className="flex flex-wrap items-center justify-between gap-2 pt-2 border-t border-border">
                            <div className="flex gap-2">
                              <select
                                value={seg.memberId ?? ''}
                                onChange={(e) =>
                                  updateSegmentMutation.mutate({
                                    planId: activePlan.id,
                                    segmentId: seg.id,
                                    body: { memberId: e.target.value },
                                  })
                                }
                                className="h-8 rounded-md border border-border bg-surface px-2 text-xs"
                              >
                                {activeGroup.members.map((m) => (
                                  <option key={m.id} value={m.id}>
                                    {m.memberName}
                                  </option>
                                ))}
                              </select>
                              <select
                                value={seg.allocatedSeconds}
                                onChange={(e) =>
                                  updateSegmentMutation.mutate({
                                    planId: activePlan.id,
                                    segmentId: seg.id,
                                    body: { allocatedSeconds: Number(e.target.value) },
                                  })
                                }
                                className="h-8 rounded-md border border-border bg-surface px-2 text-xs font-mono"
                              >
                                {[60, 120, 180, 240, 300, 360, 480].map((s) => (
                                  <option key={s} value={s}>
                                    {s / 60} min
                                  </option>
                                ))}
                              </select>
                            </div>
                            {seg.memberId && (
                              <Button
                                variant="ghost"
                                size="sm"
                                onClick={() =>
                                  api.downloadPresentationPlan(
                                    activePlan.id,
                                    'markdown',
                                    seg.memberId!
                                  )
                                }
                              >
                                <Download className="h-3.5 w-3.5" /> Cue Sheet
                              </Button>
                            )}
                          </div>
                        </CardContent>
                      </Card>
                    ))}
                  </div>

                  <div className="lg:col-span-4 space-y-4">
                    <RehearsalTimer
                      label={
                        activeRehearsalSeg
                          ? `${activeRehearsalSeg.speakerName}: ${activeRehearsalSeg.sectionTitle}`
                          : `Full Talk (${activePlan.totalDurationMinutes} min)`
                      }
                      targetSeconds={
                        activeRehearsalSeg
                          ? activeRehearsalSeg.allocatedSeconds
                          : activePlan.totalDurationMinutes * 60
                      }
                    />
                    <Card>
                      <CardHeader className="pb-2">
                        <CardTitle className="text-sm flex items-center gap-2">
                          <CheckSquare className="h-4 w-4 text-primary" /> Practice Checklist
                        </CardTitle>
                      </CardHeader>
                      <CardContent className="space-y-2 text-xs">
                        {activePlan.practiceChecklist.map((item, idx) => (
                          <label key={item} className="flex items-start gap-2 cursor-pointer">
                            <input
                              type="checkbox"
                              checked={!!checkedItems[idx]}
                              onChange={() =>
                                setCheckedItems((p) => ({ ...p, [idx]: !p[idx] }))
                              }
                              className="mt-0.5"
                            />
                            <span className={checkedItems[idx] ? 'line-through text-muted-foreground' : ''}>
                              {item}
                            </span>
                          </label>
                        ))}
                      </CardContent>
                    </Card>
                  </div>
                </div>
              )}
            </div>
          )}

          {/* TAB 3: TEAM & SHARE PLAN */}
          {tab === 'team' && (
            <div className="grid gap-5 lg:grid-cols-12 items-start">
              <Card className="lg:col-span-7">
                <CardHeader>
                  <CardTitle className="text-base">Team Members</CardTitle>
                  <CardDescription>
                    Export an individual plan for any member or the full group plan above.
                  </CardDescription>
                </CardHeader>
                <CardContent className="divide-y divide-border">
                  {activeGroup.members.map((m) => (
                    <div
                      key={m.id}
                      className="py-3 flex flex-col sm:flex-row sm:items-center justify-between gap-2"
                    >
                      <div>
                        <p className="text-sm font-medium">
                          {m.memberName}{' '}
                          <Badge variant="default" className="text-[10px] ml-1">
                            {m.role}
                          </Badge>
                        </p>
                        <p className="text-xs text-muted-foreground">
                          {m.memberEmail} · {m.availabilityHours}h/wk
                          {m.preferredFocus ? ` · ${m.preferredFocus}` : ''}
                        </p>
                      </div>
                      <div className="flex items-center gap-1">
                        <Button
                          variant="outline"
                          size="sm"
                          onClick={() => api.downloadGroupSharePlan(activeGroup.id, m.id)}
                        >
                          <Download className="h-3.5 w-3.5" /> Share Plan
                        </Button>
                        {m.role !== 'OWNER' && (
                          <Button
                            variant="ghost"
                            size="icon"
                            aria-label={`Remove ${m.memberName}`}
                            onClick={() => removeMemberMutation.mutate(m.id)}
                          >
                            <Trash2 className="h-4 w-4 text-muted-foreground hover:text-rose-600" />
                          </Button>
                        )}
                      </div>
                    </div>
                  ))}
                </CardContent>
              </Card>

              <Card className="lg:col-span-5">
                <CardHeader>
                  <CardTitle className="text-base flex items-center gap-2">
                    <UserPlus className="h-4 w-4 text-primary" /> Add Teammate
                  </CardTitle>
                  <CardDescription>
                    Teammates with this email automatically see the workspace when they sign in.
                  </CardDescription>
                </CardHeader>
                <CardContent className="space-y-3">
                  <Input
                    placeholder="Full name (e.g., Student B)"
                    value={memberName}
                    onChange={(e) => setMemberName(e.target.value)}
                  />
                  <Input
                    type="email"
                    placeholder="Email (e.g., friend@university.edu)"
                    value={memberEmail}
                    onChange={(e) => setMemberEmail(e.target.value)}
                  />
                  <div className="flex gap-2">
                    <Input
                      placeholder="Focus (e.g., Methodology)"
                      value={memberFocus}
                      onChange={(e) => setMemberFocus(e.target.value)}
                    />
                    <Input
                      type="number"
                      min={1}
                      max={60}
                      value={memberHours}
                      onChange={(e) => setMemberHours(e.target.value)}
                      className="w-24"
                      title="Weekly hours"
                    />
                  </div>
                  <Button
                    className="w-full"
                    disabled={!memberName.trim() || !memberEmail.trim() || addMemberMutation.isPending}
                    onClick={() => addMemberMutation.mutate()}
                  >
                    Add to Group
                  </Button>
                  <p className="text-[11px] text-muted-foreground">
                    Created {formatDate(activeGroup.createdAt)}
                  </p>
                </CardContent>
              </Card>
            </div>
          )}
        </>
      )}
    </div>
  );
}
