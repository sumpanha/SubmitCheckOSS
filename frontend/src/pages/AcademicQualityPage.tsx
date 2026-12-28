import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  BookOpenCheck,
  CopyCheck,
  History,
  Info,
  Plus,
  Sparkles,
  Trash2,
} from 'lucide-react';
import { api, ApiError } from '@/lib/api';
import { formatDate } from '@/lib/utils';
import type { AiSignalsResponse, CitationStyle, VersionDiffDto } from '@/types/api';
import { AssignmentWorkflowNav } from '@/components/assignments/AssignmentWorkflowNav';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Input, Label, Textarea } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Alert } from '@/components/ui/alert';

type QualityTab = 'citations' | 'similarity' | 'history' | 'ai';

export function AcademicQualityPage({ defaultTab = 'citations' }: { defaultTab?: QualityTab }) {
  const { id: assignmentId } = useParams<{ id: string }>();
  const queryClient = useQueryClient();

  const [tab, setTab] = useState<QualityTab>(defaultTab);
  const [error, setError] = useState<string | null>(null);

  // Citations state
  const [citationStyle, setCitationStyle] = useState<CitationStyle>('APA_7');
  const [harvardVariant, setHarvardVariant] = useState('Cite Them Right');

  // Similarity corpus state
  const [corpusTitle, setCorpusTitle] = useState('');
  const [corpusLabel, setCorpusLabel] = useState('');
  const [corpusText, setCorpusText] = useState('');

  // History state
  const [noteDocId, setNoteDocId] = useState('');
  const [noteText, setNoteText] = useState('');
  const [fromDocId, setFromDocId] = useState('');
  const [toDocId, setToDocId] = useState('');
  const [diffResult, setDiffResult] = useState<VersionDiffDto | null>(null);

  // AI signals state
  const [aiResponse, setAiResponse] = useState<AiSignalsResponse | null>(null);

  const { data: assignment } = useQuery({
    queryKey: ['assignment', assignmentId],
    queryFn: () => api.getAssignment(assignmentId!),
    enabled: !!assignmentId,
  });

  const { data: citationChecks = [] } = useQuery({
    queryKey: ['citation-checks', assignmentId],
    queryFn: () => api.listCitationChecks(assignmentId!),
    enabled: !!assignmentId,
  });

  const { data: corpus = [] } = useQuery({
    queryKey: ['similarity-corpus', assignmentId],
    queryFn: () => api.listSimilarityCorpus(assignmentId!),
    enabled: !!assignmentId,
  });

  const { data: similarityChecks = [] } = useQuery({
    queryKey: ['similarity-checks', assignmentId],
    queryFn: () => api.listSimilarityChecks(assignmentId!),
    enabled: !!assignmentId,
  });

  const { data: timeline } = useQuery({
    queryKey: ['revision-timeline', assignmentId],
    queryFn: () => api.getRevisionTimeline(assignmentId!),
    enabled: !!assignmentId,
  });

  const runCitationMutation = useMutation({
    mutationFn: () =>
      api.runCitationCheck(assignmentId!, {
        targetStyle: citationStyle,
        harvardVariant: citationStyle === 'HARVARD' ? harvardVariant : undefined,
      }),
    onSuccess: () => {
      setError(null);
      void queryClient.invalidateQueries({ queryKey: ['citation-checks', assignmentId] });
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Citation check failed.'),
  });

  const addCorpusMutation = useMutation({
    mutationFn: () =>
      api.addSimilarityCorpus(assignmentId!, {
        title: corpusTitle,
        sourceLabel: corpusLabel,
        contentText: corpusText,
      }),
    onSuccess: () => {
      setError(null);
      setCorpusTitle('');
      setCorpusLabel('');
      setCorpusText('');
      void queryClient.invalidateQueries({ queryKey: ['similarity-corpus', assignmentId] });
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Could not add source.'),
  });

  const deleteCorpusMutation = useMutation({
    mutationFn: (corpusId: string) => api.deleteSimilarityCorpus(assignmentId!, corpusId),
    onSuccess: () =>
      void queryClient.invalidateQueries({ queryKey: ['similarity-corpus', assignmentId] }),
  });

  const runSimilarityMutation = useMutation({
    mutationFn: () => api.runSimilarityCheck(assignmentId!),
    onSuccess: () => {
      setError(null);
      void queryClient.invalidateQueries({ queryKey: ['similarity-checks', assignmentId] });
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Similarity check failed.'),
  });

  const addNoteMutation = useMutation({
    mutationFn: () =>
      api.addRevisionNote(assignmentId!, {
        documentId: noteDocId || timeline?.versions[0]?.documentId || '',
        noteText,
      }),
    onSuccess: () => {
      setError(null);
      setNoteText('');
      void queryClient.invalidateQueries({ queryKey: ['revision-timeline', assignmentId] });
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Could not save note.'),
  });

  const compareMutation = useMutation({
    mutationFn: () => api.compareRevisionVersions(assignmentId!, fromDocId, toDocId),
    onSuccess: (res) => {
      setError(null);
      setDiffResult(res);
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Could not compare versions.'),
  });

  const aiMutation = useMutation({
    mutationFn: () => api.checkAiSignals(assignmentId!),
    onSuccess: (res) => {
      setError(null);
      setAiResponse(res);
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'AI signal check failed.'),
  });

  const latestCitation = citationChecks[0] ?? null;
  const latestSimilarity = similarityChecks[0] ?? null;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Academic Quality &amp; Revision History</h1>
        <p className="text-sm text-muted-foreground mt-1">
          {assignment?.title} — Citations, authorized similarity checks, document history, and
          experimental AI-signal disclosure.
        </p>
      </div>

      {assignmentId && <AssignmentWorkflowNav assignmentId={assignmentId} activeStep="quality" />}

      {error && <Alert variant="error">{error}</Alert>}

      <div className="flex flex-wrap gap-2" role="tablist" aria-label="Academic quality tools">
        <Button
          size="sm"
          variant={tab === 'citations' ? 'default' : 'outline'}
          onClick={() => setTab('citations')}
        >
          <BookOpenCheck className="h-3.5 w-3.5" />
          Citations &amp; References
        </Button>
        <Button
          size="sm"
          variant={tab === 'similarity' ? 'default' : 'outline'}
          onClick={() => setTab('similarity')}
        >
          <CopyCheck className="h-3.5 w-3.5" />
          Authorized Similarity
        </Button>
        <Button
          size="sm"
          variant={tab === 'history' ? 'default' : 'outline'}
          onClick={() => setTab('history')}
        >
          <History className="h-3.5 w-3.5" />
          Document History
        </Button>
        <Button
          size="sm"
          variant={tab === 'ai' ? 'default' : 'outline'}
          onClick={() => setTab('ai')}
        >
          <Sparkles className="h-3.5 w-3.5" />
          AI Signals (Experimental)
        </Button>
      </div>

      {/* TAB 1: CITATIONS */}
      {tab === 'citations' && (
        <div className="space-y-5">
          <Card>
            <CardHeader>
              <CardTitle>Citation &amp; Reference Checker</CardTitle>
              <CardDescription>
                Supports APA 7, MLA 9, IEEE, and Harvard (with institutional variant). Suggests
                fixes without silently rewriting your references.
              </CardDescription>
            </CardHeader>
            <CardContent className="flex flex-col sm:flex-row items-end gap-3">
              <div className="space-y-1.5 w-full sm:w-52">
                <Label htmlFor="cit-style">Target Citation Style</Label>
                <select
                  id="cit-style"
                  value={citationStyle}
                  onChange={(e) => setCitationStyle(e.target.value as CitationStyle)}
                  className="flex h-10 w-full rounded-lg border border-border bg-surface px-3 text-sm"
                >
                  <option value="APA_7">APA 7</option>
                  <option value="MLA_9">MLA 9</option>
                  <option value="IEEE">IEEE</option>
                  <option value="HARVARD">Harvard</option>
                </select>
              </div>
              {citationStyle === 'HARVARD' && (
                <div className="space-y-1.5 flex-1 w-full">
                  <Label htmlFor="harvard-var">Harvard institutional variant</Label>
                  <Input
                    id="harvard-var"
                    value={harvardVariant}
                    onChange={(e) => setHarvardVariant(e.target.value)}
                  />
                </div>
              )}
              <Button
                onClick={() => runCitationMutation.mutate()}
                disabled={runCitationMutation.isPending}
              >
                {runCitationMutation.isPending ? 'Checking...' : 'Check Citations'}
              </Button>
            </CardContent>
          </Card>

          {latestCitation && (
            <Card>
              <CardHeader>
                <div className="flex items-center justify-between flex-wrap gap-2">
                  <div>
                    <CardTitle>
                      Latest Citation Report · {latestCitation.documentFilename}
                    </CardTitle>
                    <CardDescription className="font-mono text-xs mt-1">
                      Style: {latestCitation.targetStyle}
                      {latestCitation.harvardVariant ? ` (${latestCitation.harvardVariant})` : ''} ·{' '}
                      {latestCitation.inTextCount} in-text · {latestCitation.referenceCount}{' '}
                      bibliography entries · {latestCitation.issueCount} issue(s)
                    </CardDescription>
                  </div>
                  <Badge variant={latestCitation.issueCount === 0 ? 'met' : 'partial'}>
                    {latestCitation.issueCount === 0
                      ? 'No structural issues detected'
                      : `${latestCitation.issueCount} item(s) to review`}
                  </Badge>
                </div>
              </CardHeader>
              <CardContent className="space-y-3">
                <Alert variant="info">{latestCitation.disclaimerText}</Alert>
                {latestCitation.issues.map((issue, idx) => (
                  <div
                    key={`${issue.type}-${idx}`}
                    className="rounded-lg border border-border p-3.5 space-y-1.5 text-sm"
                  >
                    <div className="flex items-center gap-2 flex-wrap">
                      <Badge
                        variant={
                          issue.severity === 'HIGH'
                            ? 'notMet'
                            : issue.severity === 'MEDIUM'
                              ? 'partial'
                              : 'manual'
                        }
                      >
                        {issue.type.replaceAll('_', ' ')}
                      </Badge>
                      {issue.excerpt && (
                        <code className="text-xs font-mono bg-surface-muted px-1.5 py-0.5 rounded">
                          {issue.excerpt}
                        </code>
                      )}
                    </div>
                    <p>{issue.message}</p>
                    <p className="text-xs text-muted-foreground">
                      <strong>Suggested fix:</strong> {issue.suggestedFix}
                    </p>
                  </div>
                ))}
              </CardContent>
            </Card>
          )}
        </div>
      )}

      {/* TAB 2: SIMILARITY */}
      {tab === 'similarity' && (
        <div className="space-y-5">
          <Card>
            <CardHeader>
              <CardTitle>Authorized Local Collection &amp; Similarity Check</CardTitle>
              <CardDescription>
                Compares your submission only against your uploaded workspace documents and sources
                you explicitly add below. Similarity is not automatically plagiarism.
              </CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              <div className="grid gap-3 sm:grid-cols-2">
                <Input
                  placeholder="Source title (e.g., Week 4 Lecture Notes)"
                  value={corpusTitle}
                  onChange={(e) => setCorpusTitle(e.target.value)}
                />
                <Input
                  placeholder="Authorization label (e.g., Course Reading / Prior Draft)"
                  value={corpusLabel}
                  onChange={(e) => setCorpusLabel(e.target.value)}
                />
              </div>
              <Textarea
                placeholder="Paste authorized reference text (minimum 20 characters) to include in your local similarity collection..."
                value={corpusText}
                onChange={(e) => setCorpusText(e.target.value)}
              />
              <div className="flex flex-wrap items-center justify-between gap-2">
                <Button
                  variant="secondary"
                  size="sm"
                  disabled={
                    corpusTitle.trim().length < 2 ||
                    corpusLabel.trim().length < 2 ||
                    corpusText.trim().length < 20 ||
                    addCorpusMutation.isPending
                  }
                  onClick={() => addCorpusMutation.mutate()}
                >
                  <Plus className="h-3.5 w-3.5" />
                  Add to Authorized Collection
                </Button>
                <Button
                  onClick={() => runSimilarityMutation.mutate()}
                  disabled={runSimilarityMutation.isPending}
                >
                  {runSimilarityMutation.isPending
                    ? 'Comparing passages...'
                    : 'Run Similarity Check'}
                </Button>
              </div>

              {corpus.length > 0 && (
                <div className="space-y-2 pt-2 border-t border-border">
                  <p className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
                    Authorized Local Sources ({corpus.length})
                  </p>
                  {corpus.map((c) => (
                    <div
                      key={c.id}
                      className="flex items-center justify-between rounded-lg border border-border px-3 py-2 text-xs"
                    >
                      <span>
                        <strong>{c.title}</strong> · {c.sourceLabel} ({c.wordCount} words)
                      </span>
                      <Button
                        variant="ghost"
                        size="icon"
                        className="h-7 w-7"
                        aria-label={`Remove ${c.title}`}
                        onClick={() => deleteCorpusMutation.mutate(c.id)}
                      >
                        <Trash2 className="h-3.5 w-3.5 text-muted-foreground hover:text-rose-600" />
                      </Button>
                    </div>
                  ))}
                </div>
              )}
            </CardContent>
          </Card>

          {latestSimilarity && (
            <Card>
              <CardHeader>
                <div className="flex items-center justify-between flex-wrap gap-2">
                  <div>
                    <CardTitle>
                      Similarity Overview: {latestSimilarity.overallSimilarityPercent}%
                    </CardTitle>
                    <CardDescription>{latestSimilarity.scopeDescription}</CardDescription>
                  </div>
                  <div className="flex gap-2 font-mono text-xs">
                    <Badge variant="notMet">{latestSimilarity.exactMatchCount} Exact</Badge>
                    <Badge variant="partial">
                      {latestSimilarity.nearDuplicateCount} Near-duplicate
                    </Badge>
                  </div>
                </div>
              </CardHeader>
              <CardContent className="space-y-3">
                <Alert variant="warning">{latestSimilarity.disclaimerText}</Alert>
                {latestSimilarity.matches.length === 0 ? (
                  <p className="text-sm text-muted-foreground">
                    No matching passages detected across your authorized sources.
                  </p>
                ) : (
                  latestSimilarity.matches.map((m, idx) => (
                    <div
                      key={idx}
                      className="rounded-lg border border-border p-3.5 space-y-2 text-xs"
                    >
                      <div className="flex items-center justify-between gap-2 flex-wrap">
                        <div className="flex items-center gap-2">
                          <Badge variant={m.matchType === 'EXACT' ? 'notMet' : 'partial'}>
                            {m.matchType.replace('_', ' ')} ({m.passageSimilarityPercent}%)
                          </Badge>
                          <span className="font-semibold">{m.matchedSourceTitle}</span>
                        </div>
                        <span className="text-muted-foreground">{m.matchedSourceLabel}</span>
                      </div>
                      <p className="bg-amber-50/70 dark:bg-amber-950/30 rounded px-2.5 py-1.5">
                        <strong>Submission:</strong> &ldquo;{m.submissionExcerpt}&rdquo;
                      </p>
                      <p className="text-muted-foreground px-2.5">
                        <strong>Matched source:</strong> &ldquo;{m.sourceExcerpt}&rdquo;
                      </p>
                    </div>
                  ))
                )}
              </CardContent>
            </Card>
          )}
        </div>
      )}

      {/* TAB 3: REVISION HISTORY */}
      {tab === 'history' && (
        <div className="space-y-5">
          {timeline && (
            <Alert variant="info">
              <div className="flex items-start gap-2">
                <Info className="h-4 w-4 mt-0.5 shrink-0" />
                <span>{timeline.authorshipDisclaimer}</span>
              </div>
            </Alert>
          )}

          {timeline && timeline.versions.length >= 2 && (
            <Card>
              <CardHeader>
                <CardTitle>Compare Document Versions</CardTitle>
                <CardDescription>
                  Inspect word-count changes, added/removed headings, and line changes across
                  uploads.
                </CardDescription>
              </CardHeader>
              <CardContent className="space-y-4">
                <div className="flex flex-wrap items-end gap-3">
                  <div className="space-y-1">
                    <Label htmlFor="from-ver">From version</Label>
                    <select
                      id="from-ver"
                      value={fromDocId}
                      onChange={(e) => setFromDocId(e.target.value)}
                      className="h-9 rounded-lg border border-border bg-surface px-2.5 text-sm"
                    >
                      <option value="">Select older version</option>
                      {timeline.versions.map((v) => (
                        <option key={v.documentId} value={v.documentId}>
                          v{v.versionNumber} — {v.originalFilename}
                        </option>
                      ))}
                    </select>
                  </div>
                  <div className="space-y-1">
                    <Label htmlFor="to-ver">To version</Label>
                    <select
                      id="to-ver"
                      value={toDocId}
                      onChange={(e) => setToDocId(e.target.value)}
                      className="h-9 rounded-lg border border-border bg-surface px-2.5 text-sm"
                    >
                      <option value="">Select newer version</option>
                      {timeline.versions.map((v) => (
                        <option key={v.documentId} value={v.documentId}>
                          v{v.versionNumber} — {v.originalFilename}
                        </option>
                      ))}
                    </select>
                  </div>
                  <Button
                    size="sm"
                    disabled={!fromDocId || !toDocId || compareMutation.isPending}
                    onClick={() => compareMutation.mutate()}
                  >
                    Compare Versions
                  </Button>
                </div>

                {diffResult && (
                  <div className="rounded-lg border border-border bg-surface-muted/40 p-4 space-y-2 text-xs">
                    <p className="font-semibold text-sm">{diffResult.summary}</p>
                    {diffResult.addedHeadings.length > 0 && (
                      <p className="text-emerald-700 dark:text-emerald-400">
                        + Added headings: {diffResult.addedHeadings.join(', ')}
                      </p>
                    )}
                    {diffResult.removedHeadings.length > 0 && (
                      <p className="text-rose-700 dark:text-rose-400">
                        - Removed headings: {diffResult.removedHeadings.join(', ')}
                      </p>
                    )}
                  </div>
                )}
              </CardContent>
            </Card>
          )}

          <Card>
            <CardHeader>
              <CardTitle>Submission Version Timeline</CardTitle>
              <CardDescription>
                Chronological uploads and revision notes for this assignment.
              </CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              {!timeline || timeline.versions.length === 0 ? (
                <p className="text-sm text-muted-foreground">
                  No submission versions uploaded yet.
                </p>
              ) : (
                <>
                  <div className="flex flex-col sm:flex-row gap-2">
                    <select
                      aria-label="Version for revision note"
                      value={noteDocId || timeline.versions[0].documentId}
                      onChange={(e) => setNoteDocId(e.target.value)}
                      className="h-10 rounded-lg border border-border bg-surface px-3 text-sm"
                    >
                      {timeline.versions.map((v) => (
                        <option key={v.documentId} value={v.documentId}>
                          v{v.versionNumber} ({v.originalFilename})
                        </option>
                      ))}
                    </select>
                    <Input
                      placeholder="Add a revision note (e.g., Incorporated lecturer feedback on methodology)"
                      value={noteText}
                      onChange={(e) => setNoteText(e.target.value)}
                    />
                    <Button
                      size="sm"
                      disabled={noteText.trim().length < 2 || addNoteMutation.isPending}
                      onClick={() => addNoteMutation.mutate()}
                    >
                      Add Note
                    </Button>
                  </div>

                  <div className="space-y-3">
                    {timeline.versions.map((v) => (
                      <div key={v.documentId} className="rounded-lg border border-border p-4 space-y-2">
                        <div className="flex items-center justify-between flex-wrap gap-2">
                          <div className="flex items-center gap-2">
                            <Badge variant="default" className="font-mono">
                              v{v.versionNumber}
                            </Badge>
                            <span className="font-medium text-sm">{v.originalFilename}</span>
                            {v.wordCountDeltaFromPrevious != null && (
                              <Badge
                                variant={v.wordCountDeltaFromPrevious >= 0 ? 'met' : 'partial'}
                                className="font-mono text-[11px]"
                              >
                                {v.wordCountDeltaFromPrevious >= 0 ? '+' : ''}
                                {v.wordCountDeltaFromPrevious} words
                              </Badge>
                            )}
                          </div>
                          <span className="text-xs font-mono text-muted-foreground">
                            {formatDate(v.uploadedAt)}
                          </span>
                        </div>
                        <p className="text-xs text-muted-foreground">{v.changeSummary}</p>
                        {v.notes.length > 0 && (
                          <ul className="space-y-1 pt-1 border-t border-border text-xs">
                            {v.notes.map((n) => (
                              <li key={n.id}>
                                <strong>{n.authorName}:</strong> {n.noteText}
                              </li>
                            ))}
                          </ul>
                        )}
                      </div>
                    ))}
                  </div>
                </>
              )}
            </CardContent>
          </Card>
        </div>
      )}

      {/* TAB 4: EXPERIMENTAL AI SIGNALS */}
      {tab === 'ai' && (
        <Card>
          <CardHeader>
            <div className="flex items-center gap-2 flex-wrap">
              <CardTitle>AI-Writing Signals</CardTitle>
              <Badge variant="unable">Optional · Experimental</Badge>
            </div>
            <CardDescription>
              SubmitCheck never presents statistical writing patterns as proof of AI authorship and
              never fabricates accuracy percentages.
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-4">
            <div className="flex flex-wrap items-center gap-3">
              <Button
                variant="secondary"
                onClick={() => aiMutation.mutate()}
                disabled={aiMutation.isPending}
              >
                Check Feature Availability
              </Button>
              <Link to="/settings" className="text-xs text-primary hover:underline">
                Manage opt-in toggle in Profile &amp; Settings
              </Link>
            </div>

            {aiResponse && (
              <div className="space-y-3">
                <Alert variant={aiResponse.status === 'DISABLED' ? 'info' : 'warning'}>
                  <p className="font-semibold">Status: {aiResponse.status}</p>
                  <p className="mt-1">{aiResponse.message}</p>
                </Alert>
                <ul className="list-disc pl-5 space-y-1.5 text-xs text-muted-foreground">
                  {aiResponse.importantLimitations.map((lim) => (
                    <li key={lim}>{lim}</li>
                  ))}
                </ul>
              </div>
            )}
          </CardContent>
        </Card>
      )}
    </div>
  );
}
