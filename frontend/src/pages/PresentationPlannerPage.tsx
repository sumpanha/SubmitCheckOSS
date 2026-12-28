import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  CheckSquare,
  Download,
  FileText,
  Presentation,
  Sparkles,
  Timer,
} from 'lucide-react';
import { api, ApiError } from '@/lib/api';
import type { PresentationSegmentDto } from '@/types/api';
import { RehearsalTimer } from '@/components/presentations/RehearsalTimer';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Input, Label } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Alert } from '@/components/ui/alert';

export function PresentationPlannerPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const queryClient = useQueryClient();

  const [durationMinutes, setDurationMinutes] = useState('12');
  const [planTitle, setPlanTitle] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [activeRehearsalSeg, setActiveRehearsalSeg] = useState<PresentationSegmentDto | null>(null);
  const [checkedItems, setCheckedItems] = useState<Record<number, boolean>>({});

  const { data: groups = [] } = useQuery({
    queryKey: ['groups'],
    queryFn: () => api.listGroups(),
  });

  const activeGroupId = searchParams.get('groupId') || groups[0]?.id || '';
  const activeGroup = groups.find((g) => g.id === activeGroupId) ?? null;

  const { data: plans = [], isLoading } = useQuery({
    queryKey: ['presentations', activeGroupId],
    queryFn: () => api.listPresentations(activeGroupId),
    enabled: !!activeGroupId,
  });

  const activePlan = plans[0] ?? null;

  const generateMutation = useMutation({
    mutationFn: () =>
      api.generatePresentation(activeGroupId, {
        title: planTitle || undefined,
        totalDurationMinutes: Number(durationMinutes) || 12,
      }),
    onSuccess: (created) => {
      setError(null);
      setPlanTitle('');
      setActiveRehearsalSeg(created.segments[0] ?? null);
      void queryClient.invalidateQueries({ queryKey: ['presentations', activeGroupId] });
    },
    onError: (err) =>
      setError(err instanceof ApiError ? err.message : 'Could not generate presentation plan.'),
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
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['presentations', activeGroupId] });
    },
    onError: (err) =>
      setError(err instanceof ApiError ? err.message : 'Could not update speaker segment.'),
  });

  const formatTime = (sec: number) => {
    const m = Math.floor(sec / 60);
    const s = sec % 60;
    return s === 0 ? `${m} min` : `${m}m ${s}s`;
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Presentation Role Planner</h1>
          <p className="text-sm text-muted-foreground mt-1">
            Auto-assign presentation sections and speaking time grounded strictly in your uploaded
            report.
          </p>
        </div>
        {groups.length > 0 && (
          <select
            aria-label="Select group for presentation"
            value={activeGroupId}
            onChange={(e) => setSearchParams({ groupId: e.target.value })}
            className="h-10 rounded-lg border border-border bg-surface px-3 text-sm font-medium"
          >
            {groups.map((g) => (
              <option key={g.id} value={g.id}>
                {g.name} ({g.members.length} members)
              </option>
            ))}
          </select>
        )}
      </div>

      {error && <Alert variant="error">{error}</Alert>}

      {groups.length === 0 ? (
        <Alert variant="info">
          Create a group workspace and add your teammates first to auto-assign presentation roles.{' '}
          <Link to="/groups" className="font-medium underline">
            Open Group Workspaces
          </Link>
        </Alert>
      ) : (
        <>
          <Card>
            <CardHeader>
              <CardTitle>Auto-Assign Speaker Roles</CardTitle>
              <CardDescription>
                SubmitCheck splits your uploaded File B sections evenly across{' '}
                <strong>{activeGroup?.members.length ?? 0}</strong> group member(s) and extracts
                speaking notes directly from your document without inventing findings.
              </CardDescription>
            </CardHeader>
            <CardContent className="flex flex-col sm:flex-row items-end gap-3">
              <div className="space-y-1.5 flex-1 w-full">
                <Label htmlFor="pres-title">Presentation title (optional)</Label>
                <Input
                  id="pres-title"
                  placeholder={`${activeGroup?.name ?? 'Project'} — Final Defense`}
                  value={planTitle}
                  onChange={(e) => setPlanTitle(e.target.value)}
                />
              </div>
              <div className="space-y-1.5 w-full sm:w-44">
                <Label htmlFor="pres-duration">Total duration (min)</Label>
                <Input
                  id="pres-duration"
                  type="number"
                  min={3}
                  max={90}
                  value={durationMinutes}
                  onChange={(e) => setDurationMinutes(e.target.value)}
                />
              </div>
              <Button
                className="w-full sm:w-auto"
                onClick={() => generateMutation.mutate()}
                disabled={generateMutation.isPending}
              >
                <Sparkles className="h-4 w-4" />
                {generateMutation.isPending ? 'Generating...' : 'Auto-Assign Roles'}
              </Button>
            </CardContent>
          </Card>

          {isLoading ? (
            <p className="text-sm text-muted-foreground">Loading presentation plans...</p>
          ) : !activePlan ? (
            <Card>
              <CardContent className="py-10 text-center space-y-2">
                <Presentation className="h-8 w-8 mx-auto text-muted-foreground" />
                <p className="text-sm font-medium">No presentation plan generated yet</p>
                <p className="text-xs text-muted-foreground">
                  Choose a target duration above and click &ldquo;Auto-Assign Roles&rdquo; to
                  generate balanced speaker segments and transitions.
                </p>
              </CardContent>
            </Card>
          ) : (
            <div className="grid gap-6 lg:grid-cols-12 items-start">
              <div className="lg:col-span-8 space-y-4">
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                  <div>
                    <h2 className="text-lg font-semibold">{activePlan.title}</h2>
                    <p className="text-xs text-muted-foreground font-mono">
                      Total target: {activePlan.totalDurationMinutes} min
                      {activePlan.sourceDocumentFilename
                        ? ` · Grounded in ${activePlan.sourceDocumentFilename}`
                        : ' · Outline mode (link an assignment with File B for document notes)'}
                    </p>
                  </div>
                  <div className="flex flex-wrap gap-2">
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => api.downloadPresentationPlan(activePlan.id, 'markdown')}
                    >
                      <Download className="h-3.5 w-3.5" />
                      Share Plan (.md)
                    </Button>
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => api.downloadPresentationPlan(activePlan.id, 'json')}
                    >
                      <Download className="h-3.5 w-3.5" />
                      Export JSON
                    </Button>
                  </div>
                </div>

                {activePlan.segments.map((seg) => (
                  <Card key={seg.id}>
                    <CardHeader className="pb-3">
                      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                        <div className="space-y-1">
                          <div className="flex items-center gap-2 flex-wrap">
                            <Badge variant="default" className="font-mono">
                              #{seg.segmentOrder + 1}
                            </Badge>
                            <CardTitle className="text-base">
                              {seg.speakerName} — {seg.sectionTitle}
                            </CardTitle>
                          </div>
                          {seg.sourceSectionHeading && (
                            <p className="text-xs text-muted-foreground flex items-center gap-1">
                              <FileText className="h-3 w-3 text-primary" />
                              Grounded in &ldquo;{seg.sourceSectionHeading}&rdquo;
                              {seg.sourcePage != null ? ` (Page ${seg.sourcePage})` : ''}
                            </p>
                          )}
                        </div>
                        <div className="flex items-center gap-2 shrink-0">
                          <Badge variant="roadmap" className="font-mono">
                            {formatTime(seg.allocatedSeconds)}
                          </Badge>
                          <Button
                            variant="outline"
                            size="sm"
                            onClick={() => setActiveRehearsalSeg(seg)}
                          >
                            <Timer className="h-3.5 w-3.5" />
                            Rehearse
                          </Button>
                        </div>
                      </div>
                    </CardHeader>

                    <CardContent className="space-y-3 text-sm">
                      {seg.topics.length > 0 && (
                        <div className="flex flex-wrap gap-1.5">
                          {seg.topics.map((topic) => (
                            <Badge key={topic} variant="default" className="text-[11px]">
                              {topic}
                            </Badge>
                          ))}
                        </div>
                      )}

                      <div className="rounded-lg border border-border bg-surface-muted/50 p-3">
                        <p className="text-xs font-semibold uppercase tracking-wider text-muted-foreground mb-1">
                          Document-Grounded Speaking Notes
                        </p>
                        <p className="text-xs leading-relaxed whitespace-pre-line">
                          {seg.speakingNotes}
                        </p>
                      </div>

                      {seg.transitionCue && (
                        <p className="text-xs text-muted-foreground border-l-2 border-primary/50 pl-2.5 italic">
                          {seg.transitionCue}
                        </p>
                      )}

                      {activeGroup && (
                        <div className="flex flex-wrap items-center justify-between gap-2 pt-2 border-t border-border">
                          <div className="flex flex-wrap items-center gap-2">
                            <select
                              aria-label={`Reassign speaker for ${seg.sectionTitle}`}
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
                                  Speaker: {m.memberName}
                                </option>
                              ))}
                            </select>

                            <select
                              aria-label={`Duration for ${seg.sectionTitle}`}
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
                              {[60, 120, 180, 240, 300, 360, 420, 480, 600].map((sec) => (
                                <option key={sec} value={sec}>
                                  {sec / 60} min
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
                              <Download className="h-3.5 w-3.5" />
                              Speaker Cue Sheet
                            </Button>
                          )}
                        </div>
                      )}
                    </CardContent>
                  </Card>
                ))}
              </div>

              <div className="lg:col-span-4 space-y-5">
                <RehearsalTimer
                  label={
                    activeRehearsalSeg
                      ? `${activeRehearsalSeg.speakerName}: ${activeRehearsalSeg.sectionTitle}`
                      : `Full Presentation (${activePlan.totalDurationMinutes} min)`
                  }
                  targetSeconds={
                    activeRehearsalSeg
                      ? activeRehearsalSeg.allocatedSeconds
                      : activePlan.totalDurationMinutes * 60
                  }
                />

                <Card>
                  <CardHeader className="pb-3">
                    <CardTitle className="text-sm flex items-center gap-2">
                      <CheckSquare className="h-4 w-4 text-primary" />
                      Practice Checklist
                    </CardTitle>
                  </CardHeader>
                  <CardContent className="space-y-2.5">
                    {activePlan.practiceChecklist.map((item, idx) => (
                      <label
                        key={item}
                        className="flex items-start gap-2.5 text-xs cursor-pointer"
                      >
                        <input
                          type="checkbox"
                          checked={!!checkedItems[idx]}
                          onChange={() =>
                            setCheckedItems((prev) => ({ ...prev, [idx]: !prev[idx] }))
                          }
                          className="mt-0.5 h-3.5 w-3.5 rounded border-border"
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
        </>
      )}
    </div>
  );
}
