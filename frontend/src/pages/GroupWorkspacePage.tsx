import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  Download,
  Kanban,
  Plus,
  Presentation,
  Sparkles,
  Trash2,
  UserPlus,
  Users,
} from 'lucide-react';
import { api, ApiError } from '@/lib/api';
import { formatDate } from '@/lib/utils';
import type { GroupRole } from '@/types/api';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Input, Label, Textarea } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Alert } from '@/components/ui/alert';

export function GroupWorkspacePage() {
  const queryClient = useQueryClient();
  const navigate = useNavigate();

  const [showCreate, setShowCreate] = useState(false);
  const [name, setName] = useState('');
  const [courseCode, setCourseCode] = useState('');
  const [description, setDescription] = useState('');
  const [assignmentId, setAssignmentId] = useState('');
  const [dueDate, setDueDate] = useState('');

  const [selectedGroupId, setSelectedGroupId] = useState<string>('');
  const [memberName, setMemberName] = useState('');
  const [memberEmail, setMemberEmail] = useState('');
  const [memberRole, setMemberRole] = useState<GroupRole>('MEMBER');
  const [preferredFocus, setPreferredFocus] = useState('');
  const [availabilityHours, setAvailabilityHours] = useState('6');
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const { data: groups = [], isLoading } = useQuery({
    queryKey: ['groups'],
    queryFn: () => api.listGroups(),
  });

  const { data: assignments = [] } = useQuery({
    queryKey: ['assignments'],
    queryFn: () => api.listAssignments(),
  });

  const activeGroup = groups.find((g) => g.id === selectedGroupId) ?? groups[0] ?? null;

  const createGroupMutation = useMutation({
    mutationFn: () =>
      api.createGroup({
        name,
        courseCode: courseCode || undefined,
        description: description || undefined,
        assignmentId: assignmentId || null,
        dueDate: dueDate ? new Date(dueDate).toISOString() : null,
      }),
    onSuccess: (created) => {
      setError(null);
      setName('');
      setCourseCode('');
      setDescription('');
      setAssignmentId('');
      setDueDate('');
      setShowCreate(false);
      setSelectedGroupId(created.id);
      void queryClient.invalidateQueries({ queryKey: ['groups'] });
      void queryClient.invalidateQueries({ queryKey: ['dashboard'] });
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Could not create group.'),
  });

  const addMemberMutation = useMutation({
    mutationFn: () =>
      api.addGroupMember(activeGroup!.id, {
        memberName,
        memberEmail,
        role: memberRole,
        preferredFocus: preferredFocus || undefined,
        availabilityHours: Number(availabilityHours) || 6,
      }),
    onSuccess: () => {
      setError(null);
      setMemberName('');
      setMemberEmail('');
      setPreferredFocus('');
      setAvailabilityHours('6');
      void queryClient.invalidateQueries({ queryKey: ['groups'] });
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Could not add member.'),
  });

  const removeMemberMutation = useMutation({
    mutationFn: (memberId: string) => api.removeGroupMember(activeGroup!.id, memberId),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['groups'] }),
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Could not remove member.'),
  });

  const proposeTasksMutation = useMutation({
    mutationFn: () => api.proposeTaskDistribution(activeGroup!.id),
    onSuccess: (tasks) => {
      setError(null);
      setNotice(`Proposed ${tasks.length} balanced task(s). Opening Kanban board for review...`);
      void queryClient.invalidateQueries({ queryKey: ['group-tasks', activeGroup!.id] });
      navigate(`/tasks?groupId=${activeGroup!.id}`);
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Distribution failed.'),
  });

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Group Workspaces</h1>
          <p className="text-sm text-muted-foreground mt-1">
            Invite teammates, balance responsibilities fairly, and export individual or group plans.
          </p>
        </div>
        <Button onClick={() => setShowCreate((s) => !s)}>
          <Plus className="h-4 w-4" />
          New Group Project
        </Button>
      </div>

      {error && <Alert variant="error">{error}</Alert>}
      {notice && <Alert variant="success">{notice}</Alert>}

      {showCreate && (
        <Card>
          <CardHeader>
            <CardTitle>Create a Group Assignment Workspace</CardTitle>
            <CardDescription>
              Link an existing assignment so SubmitCheck can propose tasks and presentation roles
              from your actual requirements and uploaded report.
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="grid gap-4 sm:grid-cols-2">
              <div className="space-y-1.5">
                <Label htmlFor="grp-name">Project name</Label>
                <Input
                  id="grp-name"
                  placeholder="Software Engineering Final Assignment"
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="grp-course">Course code (optional)</Label>
                <Input
                  id="grp-course"
                  placeholder="SE401"
                  value={courseCode}
                  onChange={(e) => setCourseCode(e.target.value)}
                />
              </div>
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <div className="space-y-1.5">
                <Label htmlFor="grp-assign">Link assignment (optional)</Label>
                <select
                  id="grp-assign"
                  value={assignmentId}
                  onChange={(e) => setAssignmentId(e.target.value)}
                  className="flex h-10 w-full rounded-lg border border-border bg-surface px-3 text-sm"
                >
                  <option value="">No linked assignment</option>
                  {assignments.map((a) => (
                    <option key={a.id} value={a.id}>
                      {a.title} {a.courseCode ? `(${a.courseCode})` : ''}
                    </option>
                  ))}
                </select>
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="grp-due">Group deadline (optional)</Label>
                <Input
                  id="grp-due"
                  type="datetime-local"
                  value={dueDate}
                  onChange={(e) => setDueDate(e.target.value)}
                />
              </div>
            </div>

            <div className="space-y-1.5">
              <Label htmlFor="grp-desc">Project notes (optional)</Label>
              <Textarea
                id="grp-desc"
                placeholder="Deliverables, meeting cadence, submission rules..."
                value={description}
                onChange={(e) => setDescription(e.target.value)}
              />
            </div>

            <div className="flex justify-end gap-2">
              <Button variant="outline" onClick={() => setShowCreate(false)}>
                Cancel
              </Button>
              <Button
                disabled={name.trim().length < 2 || createGroupMutation.isPending}
                onClick={() => createGroupMutation.mutate()}
              >
                {createGroupMutation.isPending ? 'Creating...' : 'Create Group'}
              </Button>
            </div>
          </CardContent>
        </Card>
      )}

      {isLoading ? (
        <p className="text-sm text-muted-foreground">Loading groups...</p>
      ) : groups.length === 0 ? (
        <Card>
          <CardContent className="py-12 text-center space-y-3">
            <Users className="h-8 w-8 mx-auto text-muted-foreground" />
            <p className="text-sm font-medium">No group workspaces yet</p>
            <p className="text-xs text-muted-foreground max-w-sm mx-auto">
              Create a group project to add teammates, auto-propose balanced tasks, and plan
              presentation speaking roles.
            </p>
            <Button size="sm" onClick={() => setShowCreate(true)}>
              Create your first group
            </Button>
          </CardContent>
        </Card>
      ) : (
        <div className="grid gap-6 lg:grid-cols-12 items-start">
          <div className="lg:col-span-4 space-y-2.5">
            {groups.map((g) => (
              <button
                key={g.id}
                type="button"
                onClick={() => setSelectedGroupId(g.id)}
                className={`w-full text-left rounded-xl border p-4 transition-colors cursor-pointer ${
                  activeGroup?.id === g.id
                    ? 'border-primary bg-surface ring-1 ring-primary/30'
                    : 'border-border bg-surface hover:bg-surface-muted/50'
                }`}
              >
                <div className="flex items-center justify-between gap-2">
                  <span className="font-semibold text-sm truncate">{g.name}</span>
                  {g.courseCode && (
                    <Badge variant="default" className="font-mono text-[11px]">
                      {g.courseCode}
                    </Badge>
                  )}
                </div>
                <p className="text-xs text-muted-foreground mt-1">
                  {g.members.length} member(s) · Due {formatDate(g.dueDate)}
                </p>
              </button>
            ))}
          </div>

          {activeGroup && (
            <div className="lg:col-span-8 space-y-5">
              <Card>
                <CardHeader className="flex flex-col sm:flex-row sm:items-start justify-between gap-3">
                  <div>
                    <CardTitle>{activeGroup.name}</CardTitle>
                    <CardDescription>
                      {activeGroup.description || 'Collaborative academic project workspace'}
                    </CardDescription>
                  </div>
                  <div className="flex flex-wrap gap-2">
                    <Button
                      size="sm"
                      onClick={() => proposeTasksMutation.mutate()}
                      disabled={proposeTasksMutation.isPending}
                    >
                      <Sparkles className="h-3.5 w-3.5" />
                      Propose Fair Tasks
                    </Button>
                    <Link to={`/tasks?groupId=${activeGroup.id}`}>
                      <Button variant="outline" size="sm">
                        <Kanban className="h-3.5 w-3.5" />
                        Task Board
                      </Button>
                    </Link>
                    <Link to={`/presentations?groupId=${activeGroup.id}`}>
                      <Button variant="outline" size="sm">
                        <Presentation className="h-3.5 w-3.5" />
                        Presentations
                      </Button>
                    </Link>
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => api.downloadGroupSharePlan(activeGroup.id)}
                    >
                      <Download className="h-3.5 w-3.5" />
                      Share Plan (.md)
                    </Button>
                  </div>
                </CardHeader>
                <CardContent className="space-y-5">
                  <div className="space-y-2.5">
                    <h3 className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
                      Team Members ({activeGroup.members.length})
                    </h3>
                    <div className="divide-y divide-border rounded-lg border border-border">
                      {activeGroup.members.map((m) => (
                        <div
                          key={m.id}
                          className="p-3 flex flex-col sm:flex-row sm:items-center justify-between gap-2"
                        >
                          <div className="min-w-0">
                            <div className="flex items-center gap-2 flex-wrap">
                              <span className="text-sm font-medium">{m.memberName}</span>
                              <Badge variant="default" className="text-[11px]">
                                {m.role}
                              </Badge>
                              <span className="text-xs font-mono text-muted-foreground">
                                {m.availabilityHours}h/wk
                              </span>
                            </div>
                            <p className="text-xs text-muted-foreground">
                              {m.memberEmail}
                              {m.preferredFocus ? ` · Focus: ${m.preferredFocus}` : ''}
                            </p>
                          </div>
                          <div className="flex items-center gap-1.5">
                            <Button
                              variant="ghost"
                              size="sm"
                              onClick={() => api.downloadGroupSharePlan(activeGroup.id, m.id)}
                            >
                              <Download className="h-3.5 w-3.5" />
                              Individual Plan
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
                    </div>
                  </div>

                  <div className="rounded-lg border border-border bg-surface-muted/40 p-4 space-y-3">
                    <h3 className="text-sm font-semibold flex items-center gap-2">
                      <UserPlus className="h-4 w-4 text-primary" />
                      Invite / Add Teammate
                    </h3>
                    <div className="grid gap-3 sm:grid-cols-2">
                      <Input
                        placeholder="Teammate name (e.g., Student B)"
                        value={memberName}
                        onChange={(e) => setMemberName(e.target.value)}
                      />
                      <Input
                        type="email"
                        placeholder="teammate@university.edu"
                        value={memberEmail}
                        onChange={(e) => setMemberEmail(e.target.value)}
                      />
                      <Input
                        placeholder="Preferred focus (e.g., Methodology, Testing)"
                        value={preferredFocus}
                        onChange={(e) => setPreferredFocus(e.target.value)}
                      />
                      <div className="flex gap-2">
                        <select
                          aria-label="Member role"
                          value={memberRole}
                          onChange={(e) => setMemberRole(e.target.value as GroupRole)}
                          className="h-10 rounded-lg border border-border bg-surface px-2.5 text-sm flex-1"
                        >
                          <option value="MEMBER">Member</option>
                          <option value="REVIEWER">Reviewer</option>
                          <option value="OWNER">Owner</option>
                        </select>
                        <Input
                          type="number"
                          min={1}
                          max={60}
                          aria-label="Weekly availability hours"
                          value={availabilityHours}
                          onChange={(e) => setAvailabilityHours(e.target.value)}
                          className="w-24"
                          title="Weekly availability hours"
                        />
                      </div>
                    </div>
                    <Button
                      size="sm"
                      disabled={
                        !memberName.trim() || !memberEmail.trim() || addMemberMutation.isPending
                      }
                      onClick={() => addMemberMutation.mutate()}
                    >
                      Add Member
                    </Button>
                  </div>
                </CardContent>
              </Card>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
