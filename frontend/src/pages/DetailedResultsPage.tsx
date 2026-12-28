import { useEffect, useMemo, useState } from 'react';
import { useParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Download, FileText, Info, Sparkles } from 'lucide-react';
import { api } from '@/lib/api';
import type { FindingDto, FindingStatus } from '@/types/api';
import { AssignmentWorkflowNav } from '@/components/assignments/AssignmentWorkflowNav';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Badge, StatusBadge } from '@/components/ui/badge';
import { Alert } from '@/components/ui/alert';
import { cn } from '@/lib/utils';

type FilterValue = 'ALL' | FindingStatus;

const FILTERS: { value: FilterValue; label: string }[] = [
  { value: 'ALL', label: 'All' },
  { value: 'NOT_MET', label: 'Not met' },
  { value: 'PARTIALLY_MET', label: 'Partially met' },
  { value: 'MET', label: 'Met' },
  { value: 'NEEDS_MANUAL_REVIEW', label: 'Manual review' },
  { value: 'UNABLE_TO_DETERMINE', label: 'Unable to determine' },
];

export function DetailedResultsPage() {
  const { id: assignmentId, analysisId } = useParams<{ id: string; analysisId: string }>();
  const [filter, setFilter] = useState<FilterValue>('ALL');
  const [selectedFindingId, setSelectedFindingId] = useState<string | null>(null);
  const [downloadErr, setDownloadErr] = useState<string | null>(null);

  const { data, isLoading, error } = useQuery({
    queryKey: ['analysis-detail', analysisId],
    queryFn: () => api.getAnalysis(analysisId!),
    enabled: !!analysisId,
  });

  const filteredFindings = useMemo(() => {
    if (!data) return [];
    if (filter === 'ALL') return data.findings;
    return data.findings.filter((f) => f.status === filter);
  }, [data, filter]);

  useEffect(() => {
    if (filteredFindings.length === 0) {
      setSelectedFindingId(null);
      return;
    }
    if (!filteredFindings.some((f) => f.id === selectedFindingId)) {
      setSelectedFindingId(filteredFindings[0].id);
    }
  }, [filteredFindings, selectedFindingId]);

  const selectedFinding: FindingDto | null =
    filteredFindings.find((f) => f.id === selectedFindingId) ?? null;

  const handleDownload = async (format: 'markdown' | 'json') => {
    if (!analysisId) return;
    setDownloadErr(null);
    try {
      await api.downloadReport(analysisId, format);
    } catch {
      setDownloadErr('Could not download report file.');
    }
  };

  if (isLoading) {
    return <p className="text-sm text-muted-foreground">Loading split-view comparison report...</p>;
  }

  if (error || !data) {
    return (
      <Alert variant="error">
        Could not load this analysis report. Please return to the assignment page and try again.
      </Alert>
    );
  }

  const { run, submissionDocument, submissionSections } = data;

  return (
    <div className="space-y-6">
      <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">{run.assignmentTitle}</h1>
          <p className="text-sm text-muted-foreground mt-1">
            Comparing confirmed requirements against{' '}
            <span className="font-mono text-foreground">{submissionDocument.originalFilename}</span>{' '}
            ({submissionDocument.wordCount ?? 0} words · {submissionDocument.pageCount ?? 0}{' '}
            page(s)/slide(s))
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <Button variant="outline" size="sm" onClick={() => handleDownload('markdown')}>
            <Download className="h-3.5 w-3.5" />
            Download Report (.md)
          </Button>
          <Button variant="outline" size="sm" onClick={() => handleDownload('json')}>
            <Download className="h-3.5 w-3.5" />
            Export JSON
          </Button>
        </div>
      </div>

      {assignmentId && (
        <AssignmentWorkflowNav
          assignmentId={assignmentId}
          activeStep="results"
          latestAnalysisId={run.id}
        />
      )}

      {downloadErr && <Alert variant="error">{downloadErr}</Alert>}

      {/* Readiness Summary Banner */}
      <Card>
        <CardContent className="pt-5 space-y-4">
          <div className="flex flex-col md:flex-row md:items-center justify-between gap-3">
            <div className="space-y-1">
              <p className="text-xs font-semibold uppercase tracking-wider text-muted-foreground">
                Submission Readiness Summary
              </p>
              <p className="text-sm font-medium">{run.summaryText}</p>
            </div>
            <div className="flex flex-wrap gap-2 font-mono text-xs shrink-0">
              <Badge variant="met">{run.metCount} Met</Badge>
              <Badge variant="partial">{run.partiallyMetCount} Partial</Badge>
              <Badge variant="notMet">{run.notMetCount} Not met</Badge>
              <Badge variant="manual">{run.manualReviewCount} Manual</Badge>
              <Badge variant="unable">{run.unableToDetermineCount} Undetermined</Badge>
            </div>
          </div>
          <div className="rounded-lg bg-surface-muted/70 border border-border px-3.5 py-2.5 text-xs text-muted-foreground flex items-start gap-2">
            <Info className="h-4 w-4 shrink-0 mt-0.5" />
            <span>{run.disclaimerText}</span>
          </div>
        </CardContent>
      </Card>

      {/* Filter Bar */}
      <div className="flex flex-wrap items-center gap-2" role="tablist" aria-label="Filter findings">
        {FILTERS.map((f) => (
          <Button
            key={f.value}
            size="sm"
            variant={filter === f.value ? 'default' : 'outline'}
            onClick={() => setFilter(f.value)}
          >
            {f.label}
          </Button>
        ))}
      </div>

      {/* Split-View Document Comparison Workspace */}
      <div className="grid gap-6 lg:grid-cols-12 items-start">
        {/* LEFT PANEL: Lecturer Requirements */}
        <section
          aria-label="Lecturer requirements"
          className="lg:col-span-5 space-y-2.5 lg:max-h-[75vh] lg:overflow-y-auto pr-1"
        >
          <h2 className="text-xs font-semibold uppercase tracking-wider text-muted-foreground px-1">
            Left Panel · Lecturer Requirements ({filteredFindings.length})
          </h2>

          {filteredFindings.length === 0 ? (
            <Card>
              <CardContent className="pt-5 text-sm text-muted-foreground">
                No requirements match the selected status filter.
              </CardContent>
            </Card>
          ) : (
            filteredFindings.map((finding) => {
              const isSelected = finding.id === selectedFinding?.id;
              return (
                <button
                  key={finding.id}
                  type="button"
                  onClick={() => setSelectedFindingId(finding.id)}
                  className={cn(
                    'w-full text-left rounded-xl border p-4 transition-colors cursor-pointer',
                    isSelected
                      ? 'border-primary bg-surface ring-1 ring-primary/30'
                      : 'border-border bg-surface hover:bg-surface-muted/50'
                  )}
                >
                  <div className="flex items-start justify-between gap-2">
                    <p className="text-sm font-semibold leading-snug">{finding.requirementTitle}</p>
                    <StatusBadge status={finding.status} />
                  </div>
                  <p className="text-xs text-muted-foreground mt-1.5 line-clamp-2">
                    {finding.explanation}
                  </p>
                  <div className="flex items-center gap-2 mt-2 text-[11px] font-mono text-muted-foreground">
                    <span>{finding.requirementCategory.replaceAll('_', ' ')}</span>
                    {finding.evidencePage != null && (
                      <>
                        <span>·</span>
                        <span>Page {finding.evidencePage}</span>
                      </>
                    )}
                  </div>
                </button>
              );
            })
          )}
        </section>

        {/* RIGHT PANEL: Student Document & Evidence */}
        <section aria-label="Student document and evidence" className="lg:col-span-7 space-y-5">
          <h2 className="text-xs font-semibold uppercase tracking-wider text-muted-foreground px-1">
            Right Panel · Student Document &amp; Evidence
          </h2>

          {selectedFinding && (
            <Card className="border-primary/40">
              <CardHeader className="pb-3">
                <div className="flex items-start justify-between gap-3 flex-wrap">
                  <div>
                    <CardTitle>{selectedFinding.requirementTitle}</CardTitle>
                    <CardDescription className="font-mono text-xs mt-1">
                      Check method: {selectedFinding.checkMethod} ·{' '}
                      {selectedFinding.aiAssisted ? 'AI-Assisted Suggestion' : 'Deterministic Rule Check'}
                    </CardDescription>
                  </div>
                  <StatusBadge status={selectedFinding.status} />
                </div>
              </CardHeader>
              <CardContent className="space-y-3 text-sm">
                <div>
                  <p className="text-xs font-semibold uppercase tracking-wider text-muted-foreground mb-1">
                    What Was Checked
                  </p>
                  <p>{selectedFinding.explanation}</p>
                </div>

                {(selectedFinding.evidenceHeading ||
                  selectedFinding.evidencePage != null ||
                  selectedFinding.evidenceExcerpt) && (
                  <div className="rounded-lg border border-border bg-surface-muted/60 p-3 space-y-1.5">
                    <p className="text-xs font-semibold text-foreground flex items-center gap-1.5">
                      <FileText className="h-3.5 w-3.5 text-primary" />
                      Evidence in {submissionDocument.originalFilename}
                      {selectedFinding.evidencePage != null &&
                        ` · Page/Slide ${selectedFinding.evidencePage}`}
                      {selectedFinding.evidenceHeading &&
                        ` · "${selectedFinding.evidenceHeading}"`}
                      {selectedFinding.evidenceParagraphIndex != null &&
                        ` (Paragraph #${selectedFinding.evidenceParagraphIndex + 1})`}
                    </p>
                    {selectedFinding.evidenceExcerpt && (
                      <blockquote className="text-xs text-muted-foreground border-l-2 border-primary/50 pl-2.5 italic">
                        &ldquo;{selectedFinding.evidenceExcerpt}&rdquo;
                      </blockquote>
                    )}
                  </div>
                )}

                {selectedFinding.recommendation && (
                  <div className="rounded-lg border border-border p-3">
                    <p className="text-xs font-semibold uppercase tracking-wider text-muted-foreground mb-1 flex items-center gap-1.5">
                      <Sparkles className="h-3.5 w-3.5 text-primary" />
                      Recommended Improvement
                    </p>
                    <p className="text-sm">{selectedFinding.recommendation}</p>
                  </div>
                )}
              </CardContent>
            </Card>
          )}

          {/* Parsed Student Document Viewer */}
          <Card>
            <CardHeader>
              <CardTitle>Parsed Student Document Sections</CardTitle>
              <CardDescription>
                Selecting a requirement on the left highlights the corresponding section below.
              </CardDescription>
            </CardHeader>
            <CardContent className="space-y-3 lg:max-h-[48vh] lg:overflow-y-auto">
              {submissionSections.length === 0 ? (
                <p className="text-sm text-muted-foreground">
                  No structured text sections were extracted from this file.
                </p>
              ) : (
                submissionSections.map((sec) => {
                  const isHighlighted =
                    selectedFinding?.evidenceHeading != null &&
                    selectedFinding.evidenceHeading === sec.heading;
                  return (
                    <article
                      key={sec.id}
                      data-highlighted={isHighlighted ? 'true' : 'false'}
                      className={cn(
                        'rounded-lg border p-3.5 space-y-1.5 transition-colors',
                        isHighlighted
                          ? 'border-primary bg-indigo-50/60 dark:bg-indigo-950/30'
                          : 'border-border bg-surface'
                      )}
                    >
                      <div className="flex items-center justify-between gap-2">
                        <h3 className="text-sm font-semibold">{sec.heading}</h3>
                        <span className="text-[11px] font-mono text-muted-foreground shrink-0">
                          {sec.pageNumber != null ? `Page ${sec.pageNumber} · ` : ''}
                          {sec.wordCount} words
                        </span>
                      </div>
                      <p className="text-xs text-muted-foreground whitespace-pre-line leading-relaxed">
                        {sec.contentText || '(Empty section)'}
                      </p>
                    </article>
                  );
                })
              )}
            </CardContent>
          </Card>
        </section>
      </div>
    </div>
  );
}
