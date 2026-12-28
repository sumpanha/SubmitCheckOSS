import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowRight, PlayCircle } from 'lucide-react';
import { api, ApiError } from '@/lib/api';
import { formatDate } from '@/lib/utils';
import { AssignmentWorkflowNav } from '@/components/assignments/AssignmentWorkflowNav';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { Alert } from '@/components/ui/alert';

export function AssignmentAnalysisPage() {
  const { id: assignmentId } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [selectedDocId, setSelectedDocId] = useState<string>('');
  const [runError, setRunError] = useState<string | null>(null);

  const { data: assignment } = useQuery({
    queryKey: ['assignment', assignmentId],
    queryFn: () => api.getAssignment(assignmentId!),
    enabled: !!assignmentId,
  });

  const { data: documents = [] } = useQuery({
    queryKey: ['documents', assignmentId],
    queryFn: () => api.listDocuments(assignmentId!),
    enabled: !!assignmentId,
  });

  const { data: requirements = [] } = useQuery({
    queryKey: ['requirements', assignmentId],
    queryFn: () => api.listRequirements(assignmentId!),
    enabled: !!assignmentId,
  });

  const { data: analyses = [] } = useQuery({
    queryKey: ['analyses', assignmentId],
    queryFn: () => api.listAssignmentAnalyses(assignmentId!),
    enabled: !!assignmentId,
  });

  const submissions = documents.filter((d) => d.documentRole === 'SUBMISSION');

  const runMutation = useMutation({
    mutationFn: () =>
      api.runAnalysis(assignmentId!, selectedDocId || submissions[0]?.id || undefined),
    onSuccess: (detail) => {
      setRunError(null);
      void queryClient.invalidateQueries({ queryKey: ['analyses', assignmentId] });
      void queryClient.invalidateQueries({ queryKey: ['dashboard'] });
      navigate(`/assignments/${assignmentId}/results/${detail.run.id}`);
    },
    onError: (err) => {
      setRunError(err instanceof ApiError ? err.message : 'Could not run comparison analysis.');
    },
  });

  const canRun = requirements.length > 0 && submissions.length > 0;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Run Assignment Analysis</h1>
        <p className="text-sm text-muted-foreground mt-1">
          {assignment?.title} — Compare your confirmed requirements against your uploaded draft.
        </p>
      </div>

      {assignmentId && (
        <AssignmentWorkflowNav
          assignmentId={assignmentId}
          activeStep="analysis"
          latestAnalysisId={analyses[0]?.id}
        />
      )}

      {runError && <Alert variant="error">{runError}</Alert>}

      <Card>
        <CardHeader>
          <CardTitle>Pre-Check Readiness</CardTitle>
          <CardDescription>
            Deterministic rule-based comparison runs locally without sharing your draft externally.
          </CardDescription>
        </CardHeader>
        <CardContent className="space-y-4">
          <div className="grid gap-3 sm:grid-cols-2 text-sm">
            <div className="rounded-lg border border-border p-3.5">
              <p className="text-xs text-muted-foreground">Confirmed Requirements</p>
              <p className="text-lg font-semibold font-mono mt-0.5">{requirements.length} items</p>
              {requirements.length === 0 && (
                <Link
                  to={`/assignments/${assignmentId}/requirements`}
                  className="text-xs text-primary hover:underline"
                >
                  Extract or add requirements first
                </Link>
              )}
            </div>

            <div className="rounded-lg border border-border p-3.5">
              <p className="text-xs text-muted-foreground">File B — Submission Draft</p>
              {submissions.length === 0 ? (
                <div className="mt-1">
                  <p className="text-sm font-medium text-rose-600">No submission uploaded</p>
                  <Link
                    to={`/assignments/${assignmentId}/upload`}
                    className="text-xs text-primary hover:underline"
                  >
                    Upload File B now
                  </Link>
                </div>
              ) : (
                <select
                  aria-label="Select submission file"
                  value={selectedDocId || submissions[0].id}
                  onChange={(e) => setSelectedDocId(e.target.value)}
                  className="mt-1.5 flex h-9 w-full rounded-md border border-border bg-surface px-2.5 text-sm"
                >
                  {submissions.map((s) => (
                    <option key={s.id} value={s.id}>
                      v{s.versionNumber} — {s.originalFilename} ({s.fileFormat})
                    </option>
                  ))}
                </select>
              )}
            </div>
          </div>

          <Button
            size="lg"
            disabled={!canRun || runMutation.isPending}
            onClick={() => runMutation.mutate()}
          >
            <PlayCircle className="h-4 w-4" />
            {runMutation.isPending ? 'Analyzing submission...' : 'Compare Requirements vs Submission'}
          </Button>
        </CardContent>
      </Card>

      {analyses.length > 0 && (
        <Card>
          <CardHeader>
            <CardTitle>Previous Analysis Runs</CardTitle>
            <CardDescription>Open any previous run to inspect its split-view report.</CardDescription>
          </CardHeader>
          <CardContent className="divide-y divide-border">
            {analyses.map((run) => (
              <div
                key={run.id}
                className="py-3 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
              >
                <div className="space-y-1">
                  <div className="flex items-center gap-2 flex-wrap">
                    <span className="text-sm font-medium">{run.submissionFilename}</span>
                    <Badge variant="default" className="font-mono text-[11px]">
                      {run.engineVersion}
                    </Badge>
                  </div>
                  <p className="text-xs text-muted-foreground font-mono">
                    {formatDate(run.startedAt)} · {run.metCount} met · {run.partiallyMetCount}{' '}
                    partial · {run.notMetCount} not met · {run.manualReviewCount} manual review
                  </p>
                </div>
                <Link to={`/assignments/${assignmentId}/results/${run.id}`}>
                  <Button variant="outline" size="sm">
                    Open Split View
                    <ArrowRight className="h-3.5 w-3.5" />
                  </Button>
                </Link>
              </div>
            ))}
          </CardContent>
        </Card>
      )}
    </div>
  );
}
