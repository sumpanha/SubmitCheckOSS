import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { CheckCircle2, ListTodo } from 'lucide-react';
import { api } from '@/lib/api';
import { formatDate } from '@/lib/utils';
import type { TaskStatus } from '@/types/api';
import { RehearsalTimer } from '@/components/presentations/RehearsalTimer';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';

export function MyTasksPage() {
  const queryClient = useQueryClient();
  const [timerMinutes, setTimerMinutes] = useState(4);

  const { data: myTasks = [], isLoading } = useQuery({
    queryKey: ['my-tasks'],
    queryFn: () => api.listMyTasks(),
  });

  const updateStatusMutation = useMutation({
    mutationFn: ({
      groupId,
      taskId,
      status,
    }: {
      groupId: string;
      taskId: string;
      status: TaskStatus;
    }) => api.updateGroupTask(groupId, taskId, { status }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['my-tasks'] });
      void queryClient.invalidateQueries({ queryKey: ['dashboard'] });
    },
  });

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">My Tasks &amp; Rehearsal Timer</h1>
        <p className="text-sm text-muted-foreground mt-1">
          Everything assigned to you across your group projects, plus a live speaking timer.
        </p>
      </div>

      <div className="grid gap-6 lg:grid-cols-12 items-start">
        <Card className="lg:col-span-7">
          <CardHeader>
            <CardTitle className="text-base">My Assigned Tasks ({myTasks.length})</CardTitle>
            <CardDescription>Update your progress directly from this checklist.</CardDescription>
          </CardHeader>
          <CardContent>
            {isLoading ? (
              <p className="text-sm text-muted-foreground py-6">Loading your tasks...</p>
            ) : myTasks.length === 0 ? (
              <div className="py-10 text-center space-y-3">
                <ListTodo className="h-8 w-8 mx-auto text-muted-foreground" />
                <p className="text-sm font-medium">No personal tasks yet</p>
                <p className="text-xs text-muted-foreground">
                  Create a group project and auto-split tasks to see your responsibilities here.
                </p>
                <Link to="/workspace">
                  <Button size="sm">Open Group &amp; Presentations</Button>
                </Link>
              </div>
            ) : (
              <div className="divide-y divide-border">
                {myTasks.map((t) => (
                  <div
                    key={t.id}
                    className="py-3.5 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
                  >
                    <div className="space-y-1">
                      <div className="flex items-center gap-2 flex-wrap">
                        {t.status === 'DONE' && (
                          <CheckCircle2 className="h-4 w-4 text-emerald-600 shrink-0" />
                        )}
                        <span
                          className={`text-sm font-medium ${
                            t.status === 'DONE' ? 'line-through text-muted-foreground' : ''
                          }`}
                        >
                          {t.title}
                        </span>
                        <Badge variant="default" className="text-[11px]">
                          {t.groupName}
                        </Badge>
                      </div>
                      <p className="text-xs text-muted-foreground font-mono">
                        {t.priority} · ~{t.estimatedHours}h · Due {formatDate(t.dueDate)}
                      </p>
                    </div>
                    <select
                      aria-label={`Status for ${t.title}`}
                      value={t.status}
                      onChange={(e) =>
                        updateStatusMutation.mutate({
                          groupId: t.groupId,
                          taskId: t.id,
                          status: e.target.value as TaskStatus,
                        })
                      }
                      className="h-9 rounded-lg border border-border bg-surface px-2.5 text-xs font-medium"
                    >
                      <option value="TODO">To Do</option>
                      <option value="IN_PROGRESS">In Progress</option>
                      <option value="REVIEW">Review</option>
                      <option value="DONE">Done</option>
                    </select>
                  </div>
                ))}
              </div>
            )}
          </CardContent>
        </Card>

        <Card className="lg:col-span-5">
          <CardHeader className="pb-3">
            <CardTitle className="text-base">Rehearsal Timer</CardTitle>
            <CardDescription>Pick your target minutes and practice speaking on pace.</CardDescription>
          </CardHeader>
          <CardContent className="space-y-3">
            <div className="flex flex-wrap gap-1.5">
              {[2, 3, 4, 5, 8, 10].map((m) => (
                <Button
                  key={m}
                  size="sm"
                  variant={timerMinutes === m ? 'default' : 'outline'}
                  onClick={() => setTimerMinutes(m)}
                >
                  {m} min
                </Button>
              ))}
            </div>
            <RehearsalTimer
              label={`Rehearsal (${timerMinutes} min target)`}
              targetSeconds={timerMinutes * 60}
            />
          </CardContent>
        </Card>
      </div>
    </div>
  );
}
