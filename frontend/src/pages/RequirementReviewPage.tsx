import { useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowRight, CheckCircle2, Plus, RefreshCw, Trash2 } from 'lucide-react';
import { api, ApiError } from '@/lib/api';
import type { RequirementCategory } from '@/types/api';
import { AssignmentWorkflowNav } from '@/components/assignments/AssignmentWorkflowNav';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Input, Label, Textarea } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Alert } from '@/components/ui/alert';

const CATEGORIES: RequirementCategory[] = [
  'REQUIRED_SECTION',
  'WORD_COUNT',
  'CITATION_STYLE',
  'MIN_REFERENCES',
  'DIAGRAM_OR_TABLE',
  'FORMATTING',
  'RUBRIC_CRITERION',
  'LEARNING_OBJECTIVE',
  'SUBMISSION_INSTRUCTION',
  'PRESENTATION',
  'DEADLINE',
  'OTHER',
];

export function RequirementReviewPage() {
  const { id: assignmentId } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [error, setError] = useState<string | null>(null);
  const [showAdd, setShowAdd] = useState(false);
  const [newCategory, setNewCategory] = useState<RequirementCategory>('REQUIRED_SECTION');
  const [newTitle, setNewTitle] = useState('');
  const [newDescription, setNewDescription] = useState('');
  const [newExpected, setNewExpected] = useState('');

  const { data: assignment } = useQuery({
    queryKey: ['assignment', assignmentId],
    queryFn: () => api.getAssignment(assignmentId!),
    enabled: !!assignmentId,
  });

  const { data: requirements = [], isLoading } = useQuery({
    queryKey: ['requirements', assignmentId],
    queryFn: () => api.listRequirements(assignmentId!),
    enabled: !!assignmentId,
  });

  const extractMutation = useMutation({
    mutationFn: () => api.extractRequirements(assignmentId!),
    onSuccess: () => {
      setError(null);
      void queryClient.invalidateQueries({ queryKey: ['requirements', assignmentId] });
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Extraction failed.'),
  });

  const addMutation = useMutation({
    mutationFn: () =>
      api.createRequirement(assignmentId!, {
        category: newCategory,
        title: newTitle,
        description: newDescription,
        expectedValue: newExpected || undefined,
        mandatory: true,
      }),
    onSuccess: () => {
      setNewTitle('');
      setNewDescription('');
      setNewExpected('');
      setShowAdd(false);
      void queryClient.invalidateQueries({ queryKey: ['requirements', assignmentId] });
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Could not add requirement.'),
  });

  const deleteMutation = useMutation({
    mutationFn: (reqId: string) => api.deleteRequirement(assignmentId!, reqId),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['requirements', assignmentId] });
    },
  });

  const confirmMutation = useMutation({
    mutationFn: () => api.confirmRequirements(assignmentId!),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['assignment', assignmentId] });
      void queryClient.invalidateQueries({ queryKey: ['requirements', assignmentId] });
      navigate(`/assignments/${assignmentId}/analysis`);
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Confirmation failed.'),
  });

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Review Extracted Requirements</h1>
          <p className="text-sm text-muted-foreground mt-1">
            {assignment?.title} — Verify, edit, or add requirements before comparing against your
            submission.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <Button
            variant="outline"
            size="sm"
            onClick={() => extractMutation.mutate()}
            disabled={extractMutation.isPending}
          >
            <RefreshCw className="h-3.5 w-3.5" />
            Re-extract from File A
          </Button>
          <Button variant="secondary" size="sm" onClick={() => setShowAdd((s) => !s)}>
            <Plus className="h-3.5 w-3.5" />
            Add Requirement
          </Button>
        </div>
      </div>

      {assignmentId && (
        <AssignmentWorkflowNav assignmentId={assignmentId} activeStep="requirements" />
      )}

      {error && <Alert variant="error">{error}</Alert>}

      {showAdd && (
        <Card>
          <CardHeader>
            <CardTitle>Add a Requirement Manually</CardTitle>
            <CardDescription>
              Capture any rubric detail or verbal instruction from your lecturer.
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-3">
            <div className="grid gap-3 sm:grid-cols-2">
              <div className="space-y-1.5">
                <Label htmlFor="req-cat">Category</Label>
                <select
                  id="req-cat"
                  value={newCategory}
                  onChange={(e) => setNewCategory(e.target.value as RequirementCategory)}
                  className="flex h-10 w-full rounded-lg border border-border bg-surface px-3 text-sm"
                >
                  {CATEGORIES.map((c) => (
                    <option key={c} value={c}>
                      {c.replaceAll('_', ' ')}
                    </option>
                  ))}
                </select>
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="req-expected">Expected value (optional)</Label>
                <Input
                  id="req-expected"
                  placeholder="e.g., Methodology or min:1500,max:2500 or APA_7"
                  value={newExpected}
                  onChange={(e) => setNewExpected(e.target.value)}
                />
              </div>
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="req-title">Title</Label>
              <Input
                id="req-title"
                placeholder="e.g., Required Section: Limitations"
                value={newTitle}
                onChange={(e) => setNewTitle(e.target.value)}
              />
            </div>
            <div className="space-y-1.5">
              <Label htmlFor="req-desc">Description</Label>
              <Textarea
                id="req-desc"
                placeholder="Describe what must be present in the submission..."
                value={newDescription}
                onChange={(e) => setNewDescription(e.target.value)}
              />
            </div>
            <div className="flex justify-end gap-2">
              <Button variant="outline" size="sm" onClick={() => setShowAdd(false)}>
                Cancel
              </Button>
              <Button
                size="sm"
                disabled={!newTitle.trim() || !newDescription.trim() || addMutation.isPending}
                onClick={() => addMutation.mutate()}
              >
                Save Requirement
              </Button>
            </div>
          </CardContent>
        </Card>
      )}

      {isLoading ? (
        <p className="text-sm text-muted-foreground">Loading requirements...</p>
      ) : requirements.length === 0 ? (
        <Alert variant="warning">
          No requirements extracted yet. Upload File A and click &ldquo;Re-extract from File
          A&rdquo;, or add requirements manually above.
        </Alert>
      ) : (
        <div className="space-y-3">
          {requirements.map((item) => (
            <Card key={item.id}>
              <CardContent className="pt-4 flex items-start justify-between gap-4">
                <div className="space-y-1.5 min-w-0">
                  <div className="flex items-center gap-2 flex-wrap">
                    <Badge variant="default" className="font-mono text-[11px]">
                      {item.category.replaceAll('_', ' ')}
                    </Badge>
                    <h3 className="text-sm font-semibold">{item.title}</h3>
                    {item.expectedValue && (
                      <Badge variant="roadmap" className="font-mono text-[11px]">
                        Target: {item.expectedValue}
                      </Badge>
                    )}
                    {item.userVerified && (
                      <Badge variant="met" className="text-[11px]">
                        <CheckCircle2 className="h-3 w-3" />
                        Verified
                      </Badge>
                    )}
                  </div>
                  <p className="text-sm text-muted-foreground">{item.description}</p>
                  {item.sourceQuote && (
                    <p className="text-xs text-muted-foreground border-l-2 border-border pl-2.5 italic">
                      File A{item.sourcePage ? ` (p. ${item.sourcePage})` : ''}: &ldquo;
                      {item.sourceQuote}&rdquo;
                    </p>
                  )}
                </div>
                <Button
                  variant="ghost"
                  size="icon"
                  aria-label={`Remove ${item.title}`}
                  onClick={() => deleteMutation.mutate(item.id)}
                >
                  <Trash2 className="h-4 w-4 text-muted-foreground hover:text-rose-600" />
                </Button>
              </CardContent>
            </Card>
          ))}
        </div>
      )}

      <Card>
        <CardContent className="pt-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <p className="text-sm text-muted-foreground">
            <strong>{requirements.length}</strong> requirement(s) ready for confirmation. Confirming
            locks in your checklist for comparison against File B.
          </p>
          <Button
            onClick={() => confirmMutation.mutate()}
            disabled={requirements.length === 0 || confirmMutation.isPending}
          >
            {confirmMutation.isPending ? 'Confirming...' : 'Confirm Requirements & Continue'}
            <ArrowRight className="h-4 w-4" />
          </Button>
        </CardContent>
      </Card>
    </div>
  );
}
