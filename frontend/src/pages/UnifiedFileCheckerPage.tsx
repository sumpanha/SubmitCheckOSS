import { useEffect, useMemo, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  BookOpenCheck,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  CopyCheck,
  Download,
  FileCheck2,
  FileSearch,
  FileText,
  FileUp,
  History,
  Info,
  Play,
  Plus,
  RefreshCw,
  Sparkles,
  SplitSquareHorizontal,
  Trash2,
} from 'lucide-react';
import { api, ApiError } from '@/lib/api';
import { cn, formatBytes, formatDate } from '@/lib/utils';
import type {
  AiSignalsResponse,
  CitationStyle,
  FindingStatus,
  RequirementCategory,
  VersionDiffDto,
} from '@/types/api';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Input, Label, Textarea } from '@/components/ui/input';
import { Badge, StatusBadge } from '@/components/ui/badge';
import { Alert } from '@/components/ui/alert';

type CheckerTab = 'results' | 'requirements' | 'citations' | 'similarity' | 'history';
type FilterValue = 'ALL' | FindingStatus;

const FILTERS: { value: FilterValue; label: string }[] = [
  { value: 'ALL', label: 'All' },
  { value: 'NOT_MET', label: 'Not met' },
  { value: 'PARTIALLY_MET', label: 'Partial' },
  { value: 'MET', label: 'Met' },
  { value: 'NEEDS_MANUAL_REVIEW', label: 'Manual review' },
  { value: 'UNABLE_TO_DETERMINE', label: 'Undetermined' },
];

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

export function UnifiedFileCheckerPage() {
  const { id: routeAssignmentId } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  // New-check staged files (allows dropping File A & File B with zero prior forms!)
  const [stagedTitle, setStagedTitle] = useState('');
  const [stagedFileA, setStagedFileA] = useState<File | null>(null);
  const [stagedFileB, setStagedFileB] = useState<File | null>(null);
  const [uploadPanelOpen, setUploadPanelOpen] = useState(true);

  const [activeTab, setActiveTab] = useState<CheckerTab>('results');
  const [error, setError] = useState<string | null>(null);
  const [statusMessage, setStatusMessage] = useState<string | null>(null);

  // Split-view state
  const [filter, setFilter] = useState<FilterValue>('ALL');
  const [selectedFindingId, setSelectedFindingId] = useState<string | null>(null);

  // Requirements inline add
  const [showAddReq, setShowAddReq] = useState(false);
  const [newReqCategory, setNewReqCategory] = useState<RequirementCategory>('REQUIRED_SECTION');
  const [newReqTitle, setNewReqTitle] = useState('');
  const [newReqDesc, setNewReqDesc] = useState('');
  const [newReqExpected, setNewReqExpected] = useState('');

  // Citations state
  const [citationStyle, setCitationStyle] = useState<CitationStyle>('APA_7');
  const [harvardVariant, setHarvardVariant] = useState('Cite Them Right');

  // Similarity state
  const [corpusTitle, setCorpusTitle] = useState('');
  const [corpusLabel, setCorpusLabel] = useState('');
  const [corpusText, setCorpusText] = useState('');

  // History & AI state
  const [noteText, setNoteText] = useState('');
  const [fromDocId, setFromDocId] = useState('');
  const [toDocId, setToDocId] = useState('');
  const [diffResult, setDiffResult] = useState<VersionDiffDto | null>(null);
  const [aiResponse, setAiResponse] = useState<AiSignalsResponse | null>(null);

  const { data: assignments = [] } = useQuery({
    queryKey: ['assignments'],
    queryFn: () => api.listAssignments(),
  });

  const activeId = routeAssignmentId || '';

  const { data: assignment } = useQuery({
    queryKey: ['assignment', activeId],
    queryFn: () => api.getAssignment(activeId),
    enabled: !!activeId,
  });

  const { data: documents = [] } = useQuery({
    queryKey: ['documents', activeId],
    queryFn: () => api.listDocuments(activeId),
    enabled: !!activeId,
  });

  const { data: requirements = [] } = useQuery({
    queryKey: ['requirements', activeId],
    queryFn: () => api.listRequirements(activeId),
    enabled: !!activeId,
  });

  const { data: analyses = [] } = useQuery({
    queryKey: ['analyses', activeId],
    queryFn: () => api.listAssignmentAnalyses(activeId),
    enabled: !!activeId,
  });

  const latestAnalysisId = analyses[0]?.id;

  const { data: latestAnalysis } = useQuery({
    queryKey: ['analysis-detail', latestAnalysisId],
    queryFn: () => api.getAnalysis(latestAnalysisId!),
    enabled: !!latestAnalysisId,
  });

  const { data: citationChecks = [] } = useQuery({
    queryKey: ['citation-checks', activeId],
    queryFn: () => api.listCitationChecks(activeId),
    enabled: !!activeId && activeTab === 'citations',
  });

  const { data: corpus = [] } = useQuery({
    queryKey: ['similarity-corpus', activeId],
    queryFn: () => api.listSimilarityCorpus(activeId),
    enabled: !!activeId && activeTab === 'similarity',
  });

  const { data: similarityChecks = [] } = useQuery({
    queryKey: ['similarity-checks', activeId],
    queryFn: () => api.listSimilarityChecks(activeId),
    enabled: !!activeId && activeTab === 'similarity',
  });

  const { data: timeline } = useQuery({
    queryKey: ['revision-timeline', activeId],
    queryFn: () => api.getRevisionTimeline(activeId),
    enabled: !!activeId && activeTab === 'history',
  });

  const reqDocs = documents.filter((d) => d.documentRole === 'REQUIREMENT');
  const subDocs = documents.filter((d) => d.documentRole === 'SUBMISSION');

  // Auto-collapse uploader once results load so Split-View takes center stage
  useEffect(() => {
    if (latestAnalysis && activeId) {
      setUploadPanelOpen(false);
    } else if (!activeId) {
      setUploadPanelOpen(true);
    }
  }, [activeId, latestAnalysis?.run.id]);

  const filteredFindings = useMemo(() => {
    if (!latestAnalysis) return [];
    if (filter === 'ALL') return latestAnalysis.findings;
    return latestAnalysis.findings.filter((f) => f.status === filter);
  }, [latestAnalysis, filter]);

  useEffect(() => {
    if (filteredFindings.length === 0) {
      setSelectedFindingId(null);
    } else if (!filteredFindings.some((f) => f.id === selectedFindingId)) {
      setSelectedFindingId(filteredFindings[0].id);
    }
  }, [filteredFindings, selectedFindingId]);

  const selectedFinding = filteredFindings.find((f) => f.id === selectedFindingId) ?? null;

  const invalidateAll = (id: string) => {
    void queryClient.invalidateQueries({ queryKey: ['assignments'] });
    void queryClient.invalidateQueries({ queryKey: ['assignment', id] });
    void queryClient.invalidateQueries({ queryKey: ['documents', id] });
    void queryClient.invalidateQueries({ queryKey: ['requirements', id] });
    void queryClient.invalidateQueries({ queryKey: ['analyses', id] });
    void queryClient.invalidateQueries({ queryKey: ['dashboard'] });
  };

  // ONE-CLICK FLOW: create (if needed) + upload staged files + extract + confirm + compare!
  const runInstantCheckMutation = useMutation({
    mutationFn: async () => {
      setError(null);
      setStatusMessage('Preparing assignment...');
      let targetId = activeId;

      if (!targetId) {
        if (!stagedFileA || !stagedFileB) {
          throw new Error('Please choose both File A (Assignment Brief) and File B (Your Draft).');
        }
        const inferredTitle =
          stagedTitle.trim() ||
          stagedFileB.name.replace(/\.[^.]+$/, '').replace(/[_-]+/g, ' ') ||
          'Assignment Check';
        const created = await api.createAssignment({ title: inferredTitle });
        targetId = created.id;
      }

      let uploadedNewFileA = false;
      if (stagedFileA) {
        setStatusMessage(`Uploading File A (${stagedFileA.name})...`);
        await api.uploadDocument(targetId, 'REQUIREMENT', stagedFileA);
        uploadedNewFileA = true;
      }
      let latestSubDocId: string | undefined;
      if (stagedFileB) {
        setStatusMessage(`Uploading File B (${stagedFileB.name})...`);
        const uploadedB = await api.uploadDocument(targetId, 'SUBMISSION', stagedFileB);
        latestSubDocId = uploadedB.document.id;
      }

      if (uploadedNewFileA || requirements.length === 0) {
        setStatusMessage('Extracting requirements from File A...');
        const extracted = await api.extractRequirements(targetId);
        if (extracted.length === 0) {
          return { targetId, needsManualReqs: true };
        }
      }

      setStatusMessage('Comparing requirements against File B...');
      await api.confirmRequirements(targetId);
      await api.runAnalysis(targetId, latestSubDocId);
      return { targetId, needsManualReqs: false };
    },
    onSuccess: ({ targetId, needsManualReqs }) => {
      setStatusMessage(null);
      setStagedFileA(null);
      setStagedFileB(null);
      setStagedTitle('');
      invalidateAll(targetId);
      if (targetId !== activeId) {
        navigate(`/check/${targetId}`, { replace: true });
      }
      if (needsManualReqs) {
        setActiveTab('requirements');
        setError(
          'No structured rules were auto-detected from File A. Add your requirements below and click Re-Compare.'
        );
      } else {
        setActiveTab('results');
        setUploadPanelOpen(false);
      }
    },
    onError: (err) => {
      setStatusMessage(null);
      setError(err instanceof ApiError || err instanceof Error ? err.message : 'Check failed.');
    },
  });

  const recompareMutation = useMutation({
    mutationFn: async () => {
      await api.confirmRequirements(activeId);
      return api.runAnalysis(activeId);
    },
    onSuccess: () => {
      setError(null);
      invalidateAll(activeId);
      setActiveTab('results');
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Comparison failed.'),
  });

  const addReqMutation = useMutation({
    mutationFn: () =>
      api.createRequirement(activeId, {
        category: newReqCategory,
        title: newReqTitle,
        description: newReqDesc,
        expectedValue: newReqExpected || undefined,
        mandatory: true,
      }),
    onSuccess: () => {
      setNewReqTitle('');
      setNewReqDesc('');
      setNewReqExpected('');
      setShowAddReq(false);
      void queryClient.invalidateQueries({ queryKey: ['requirements', activeId] });
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Could not add requirement.'),
  });

  const deleteReqMutation = useMutation({
    mutationFn: (reqId: string) => api.deleteRequirement(activeId, reqId),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['requirements', activeId] }),
  });

  const citationMutation = useMutation({
    mutationFn: () =>
      api.runCitationCheck(activeId, {
        targetStyle: citationStyle,
        harvardVariant: citationStyle === 'HARVARD' ? harvardVariant : undefined,
      }),
    onSuccess: () => {
      setError(null);
      void queryClient.invalidateQueries({ queryKey: ['citation-checks', activeId] });
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Citation check failed.'),
  });

  const addCorpusMutation = useMutation({
    mutationFn: () =>
      api.addSimilarityCorpus(activeId, {
        title: corpusTitle,
        sourceLabel: corpusLabel,
        contentText: corpusText,
      }),
    onSuccess: () => {
      setCorpusTitle('');
      setCorpusLabel('');
      setCorpusText('');
      void queryClient.invalidateQueries({ queryKey: ['similarity-corpus', activeId] });
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Could not add source.'),
  });

  const similarityMutation = useMutation({
    mutationFn: () => api.runSimilarityCheck(activeId),
    onSuccess: () => {
      setError(null);
      void queryClient.invalidateQueries({ queryKey: ['similarity-checks', activeId] });
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Similarity check failed.'),
  });

  const addNoteMutation = useMutation({
    mutationFn: () =>
      api.addRevisionNote(activeId, {
        documentId: timeline?.versions[0]?.documentId || '',
        noteText,
      }),
    onSuccess: () => {
      setNoteText('');
      void queryClient.invalidateQueries({ queryKey: ['revision-timeline', activeId] });
    },
  });

  const compareVersionsMutation = useMutation({
    mutationFn: () => api.compareRevisionVersions(activeId, fromDocId, toDocId),
    onSuccess: (res) => setDiffResult(res),
  });

  const aiMutation = useMutation({
    mutationFn: () => api.checkAiSignals(activeId),
    onSuccess: (res) => setAiResponse(res),
  });

  const hasFileA = Boolean(stagedFileA || reqDocs.length > 0);
  const hasFileB = Boolean(stagedFileB || subDocs.length > 0);
  const canRunCheck = hasFileA && hasFileB && !runInstantCheckMutation.isPending;

  return (
    <div className="space-y-5">
      {/* Unified Top Bar: Switch Saved Check or Start Fresh */}
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-3 pb-3 border-b border-border">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">
            {assignment ? assignment.title : 'File Checker'}
          </h1>
          <p className="text-sm text-muted-foreground">
            Upload your university brief (File A) and your draft (File B) — everything stays in one
            place.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {assignments.length > 0 && (
            <select
              aria-label="Switch saved assignment"
              value={activeId}
              onChange={(e) => {
                setError(null);
                setStagedFileA(null);
                setStagedFileB(null);
                navigate(e.target.value ? `/check/${e.target.value}` : '/check');
              }}
              className="h-9 rounded-lg border border-border bg-surface px-3 text-sm max-w-[230px]"
            >
              <option value="">+ Start New File Check</option>
              {assignments.map((a) => (
                <option key={a.id} value={a.id}>
                  {a.title} {a.courseCode ? `(${a.courseCode})` : ''}
                </option>
              ))}
            </select>
          )}

          {activeId && (
            <Button
              variant="outline"
              size="sm"
              onClick={() => setUploadPanelOpen((v) => !v)}
            >
              <FileUp className="h-3.5 w-3.5" />
              {uploadPanelOpen ? 'Hide Files' : 'Upload / Replace Files'}
              {uploadPanelOpen ? (
                <ChevronUp className="h-3.5 w-3.5" />
              ) : (
                <ChevronDown className="h-3.5 w-3.5" />
              )}
            </Button>
          )}

          {latestAnalysis && (
            <Button
              variant="outline"
              size="sm"
              onClick={() => api.downloadReport(latestAnalysis.run.id, 'markdown')}
            >
              <Download className="h-3.5 w-3.5" />
              Report (.md)
            </Button>
          )}
        </div>
      </div>

      {error && <Alert variant="error">{error}</Alert>}
      {statusMessage && <Alert variant="info">{statusMessage}</Alert>}

      {/* Collapsible 2-File Dropzone Panel */}
      {uploadPanelOpen && (
        <Card className="border-primary/25">
          <CardContent className="pt-5 space-y-4">
            {!activeId && (
              <div className="max-w-md space-y-1">
                <Label htmlFor="quick-title" className="text-xs text-muted-foreground">
                  Assignment name (optional — auto-named from your file if blank)
                </Label>
                <Input
                  id="quick-title"
                  placeholder="e.g., CS301 Distributed Systems Report"
                  value={stagedTitle}
                  onChange={(e) => setStagedTitle(e.target.value)}
                />
              </div>
            )}

            <div className="grid gap-4 md:grid-cols-2">
              {/* File A Dropzone */}
              <div className="rounded-xl border-2 border-dashed border-border bg-surface-muted/30 p-4 space-y-2.5">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-sm font-semibold">1. File A — Assignment Brief</span>
                  <Badge variant={hasFileA ? 'met' : 'default'}>
                    {hasFileA ? 'Ready' : 'Required'}
                  </Badge>
                </div>
                <p className="text-xs text-muted-foreground">
                  Lecturer instructions or rubric (PDF, DOCX, TXT)
                </p>
                <label className="inline-flex items-center gap-2 rounded-lg border border-border bg-surface px-3 py-2 text-xs font-medium hover:bg-surface-muted cursor-pointer">
                  <FileUp className="h-3.5 w-3.5 text-primary" />
                  {stagedFileA ? 'Change File A' : reqDocs.length > 0 ? 'Upload Newer File A' : 'Choose File A'}
                  <input
                    type="file"
                    accept=".pdf,.docx,.txt"
                    className="sr-only"
                    onChange={(e) => setStagedFileA(e.target.files?.[0] ?? null)}
                  />
                </label>
                {stagedFileA && (
                  <p className="text-xs font-mono text-emerald-700 dark:text-emerald-400 truncate">
                    Selected: {stagedFileA.name} ({formatBytes(stagedFileA.size)})
                  </p>
                )}
                {!stagedFileA && reqDocs[0] && (
                  <p className="text-xs font-mono text-muted-foreground truncate">
                    Uploaded: {reqDocs[0].originalFilename} ({reqDocs[0].wordCount ?? 0} words)
                  </p>
                )}
              </div>

              {/* File B Dropzone */}
              <div className="rounded-xl border-2 border-dashed border-border bg-surface-muted/30 p-4 space-y-2.5">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-sm font-semibold">2. File B — Your Submission</span>
                  <Badge variant={hasFileB ? 'met' : 'default'}>
                    {hasFileB ? 'Ready' : 'Required'}
                  </Badge>
                </div>
                <p className="text-xs text-muted-foreground">
                  Your report, slides, or video (PDF, DOCX, PPTX, TXT, MP4)
                </p>
                <label className="inline-flex items-center gap-2 rounded-lg border border-border bg-surface px-3 py-2 text-xs font-medium hover:bg-surface-muted cursor-pointer">
                  <FileUp className="h-3.5 w-3.5 text-primary" />
                  {stagedFileB ? 'Change File B' : subDocs.length > 0 ? 'Upload New Version' : 'Choose File B'}
                  <input
                    type="file"
                    accept=".pdf,.docx,.pptx,.txt,.mp4"
                    className="sr-only"
                    onChange={(e) => setStagedFileB(e.target.files?.[0] ?? null)}
                  />
                </label>
                {stagedFileB && (
                  <p className="text-xs font-mono text-emerald-700 dark:text-emerald-400 truncate">
                    Selected: {stagedFileB.name} ({formatBytes(stagedFileB.size)})
                  </p>
                )}
                {!stagedFileB && subDocs[0] && (
                  <p className="text-xs font-mono text-muted-foreground truncate">
                    Uploaded v{subDocs[0].versionNumber}: {subDocs[0].originalFilename} (
                    {subDocs[0].wordCount ?? 0} words)
                  </p>
                )}
              </div>
            </div>

            <div className="flex flex-wrap items-center justify-between gap-3 pt-1">
              <p className="text-xs text-muted-foreground">
                Runs locally &amp; deterministically — your documents never leave the server without
                consent.
              </p>
              <Button
                size="lg"
                disabled={!canRunCheck}
                onClick={() => runInstantCheckMutation.mutate()}
              >
                <Play className="h-4 w-4" />
                {runInstantCheckMutation.isPending
                  ? 'Checking Submission...'
                  : 'Compare File A vs File B'}
              </Button>
            </div>
          </CardContent>
        </Card>
      )}

      {/* Unified Tabs — No Page Jumping! */}
      {activeId && (
        <>
          <div className="flex flex-wrap gap-1.5 border-b border-border pb-3" role="tablist">
            {(
              [
                { id: 'results', label: 'Split-View Results', icon: SplitSquareHorizontal },
                { id: 'requirements', label: `Requirements (${requirements.length})`, icon: FileSearch },
                { id: 'citations', label: 'Citations', icon: BookOpenCheck },
                { id: 'similarity', label: 'Similarity', icon: CopyCheck },
                { id: 'history', label: 'Versions & AI Info', icon: History },
              ] as const
            ).map((t) => {
              const Icon = t.icon;
              return (
                <Button
                  key={t.id}
                  size="sm"
                  variant={activeTab === t.id ? 'default' : 'ghost'}
                  onClick={() => setActiveTab(t.id)}
                >
                  <Icon className="h-3.5 w-3.5" />
                  {t.label}
                </Button>
              );
            })}
          </div>

          {/* TAB 1: SPLIT-VIEW RESULTS */}
          {activeTab === 'results' && (
            !latestAnalysis ? (
              <Card>
                <CardContent className="py-10 text-center space-y-2">
                  <FileCheck2 className="h-8 w-8 mx-auto text-muted-foreground" />
                  <p className="text-sm font-medium">No comparison run yet</p>
                  <p className="text-xs text-muted-foreground">
                    Upload File A and File B above and click &ldquo;Compare File A vs File B&rdquo;.
                  </p>
                </CardContent>
              </Card>
            ) : (
              <div className="space-y-4">
                <Card>
                  <CardContent className="pt-4 space-y-3">
                    <div className="flex flex-col md:flex-row md:items-center justify-between gap-2">
                      <p className="text-sm font-medium">{latestAnalysis.run.summaryText}</p>
                      <div className="flex flex-wrap gap-1.5 font-mono text-xs shrink-0">
                        <Badge variant="met">{latestAnalysis.run.metCount} Met</Badge>
                        <Badge variant="partial">{latestAnalysis.run.partiallyMetCount} Partial</Badge>
                        <Badge variant="notMet">{latestAnalysis.run.notMetCount} Not met</Badge>
                        <Badge variant="manual">{latestAnalysis.run.manualReviewCount} Manual</Badge>
                      </div>
                    </div>
                    <p className="text-xs text-muted-foreground flex items-start gap-1.5">
                      <Info className="h-3.5 w-3.5 mt-0.5 shrink-0" />
                      {latestAnalysis.run.disclaimerText}
                    </p>
                  </CardContent>
                </Card>

                <div className="flex flex-wrap gap-1.5">
                  {FILTERS.map((f) => (
                    <Button
                      key={f.value}
                      size="sm"
                      variant={filter === f.value ? 'secondary' : 'ghost'}
                      onClick={() => setFilter(f.value)}
                    >
                      {f.label}
                    </Button>
                  ))}
                </div>

                <div className="grid gap-5 lg:grid-cols-12 items-start">
                  <div className="lg:col-span-5 space-y-2 lg:max-h-[68vh] lg:overflow-y-auto pr-1">
                    {filteredFindings.map((f) => (
                      <button
                        key={f.id}
                        type="button"
                        onClick={() => setSelectedFindingId(f.id)}
                        className={cn(
                          'w-full text-left rounded-xl border p-3.5 transition-colors cursor-pointer',
                          selectedFinding?.id === f.id
                            ? 'border-primary bg-surface ring-1 ring-primary/30'
                            : 'border-border bg-surface hover:bg-surface-muted/50'
                        )}
                      >
                        <div className="flex items-start justify-between gap-2">
                          <p className="text-sm font-semibold">{f.requirementTitle}</p>
                          <StatusBadge status={f.status} />
                        </div>
                        <p className="text-xs text-muted-foreground mt-1 line-clamp-2">
                          {f.explanation}
                        </p>
                      </button>
                    ))}
                  </div>

                  <div className="lg:col-span-7 space-y-4">
                    {selectedFinding && (
                      <Card className="border-primary/40">
                        <CardHeader className="pb-2">
                          <div className="flex items-center justify-between gap-2 flex-wrap">
                            <CardTitle className="text-base">{selectedFinding.requirementTitle}</CardTitle>
                            <StatusBadge status={selectedFinding.status} />
                          </div>
                        </CardHeader>
                        <CardContent className="space-y-3 text-sm">
                          <p>{selectedFinding.explanation}</p>
                          {selectedFinding.evidenceExcerpt && (
                            <div className="rounded-lg bg-surface-muted/60 border border-border p-3 text-xs space-y-1">
                              <p className="font-semibold flex items-center gap-1.5">
                                <FileText className="h-3.5 w-3.5 text-primary" />
                                Evidence
                                {selectedFinding.evidencePage != null && ` · Page ${selectedFinding.evidencePage}`}
                                {selectedFinding.evidenceHeading && ` · "${selectedFinding.evidenceHeading}"`}
                              </p>
                              <p className="italic text-muted-foreground">
                                &ldquo;{selectedFinding.evidenceExcerpt}&rdquo;
                              </p>
                            </div>
                          )}
                          {selectedFinding.recommendation && (
                            <p className="text-xs text-muted-foreground">
                              <strong className="text-foreground">Recommended fix:</strong>{' '}
                              {selectedFinding.recommendation}
                            </p>
                          )}
                        </CardContent>
                      </Card>
                    )}

                    <Card>
                      <CardHeader className="pb-2">
                        <CardTitle className="text-sm">
                          Your Submission ({latestAnalysis.submissionDocument.originalFilename})
                        </CardTitle>
                      </CardHeader>
                      <CardContent className="space-y-2.5 lg:max-h-[42vh] lg:overflow-y-auto">
                        {latestAnalysis.submissionSections.map((sec) => {
                          const highlighted = selectedFinding?.evidenceHeading === sec.heading;
                          return (
                            <article
                              key={sec.id}
                              className={cn(
                                'rounded-lg border p-3 text-xs space-y-1',
                                highlighted
                                  ? 'border-primary bg-indigo-50/60 dark:bg-indigo-950/30'
                                  : 'border-border bg-surface'
                              )}
                            >
                              <div className="flex justify-between font-semibold">
                                <span>{sec.heading}</span>
                                <span className="font-mono text-muted-foreground">
                                  {sec.wordCount}w
                                </span>
                              </div>
                              <p className="text-muted-foreground whitespace-pre-line">
                                {sec.contentText}
                              </p>
                            </article>
                          );
                        })}
                      </CardContent>
                    </Card>
                  </div>
                </div>
              </div>
            )
          )}

          {/* TAB 2: REQUIREMENTS REVIEW & EDIT */}
          {activeTab === 'requirements' && (
            <div className="space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <p className="text-sm text-muted-foreground">
                  Adjust extracted requirements from File A, then click <strong>Re-Compare</strong>.
                </p>
                <div className="flex gap-2">
                  <Button variant="outline" size="sm" onClick={() => setShowAddReq((s) => !s)}>
                    <Plus className="h-3.5 w-3.5" />
                    Add Requirement
                  </Button>
                  <Button
                    size="sm"
                    disabled={requirements.length === 0 || subDocs.length === 0 || recompareMutation.isPending}
                    onClick={() => recompareMutation.mutate()}
                  >
                    <RefreshCw className="h-3.5 w-3.5" />
                    {recompareMutation.isPending ? 'Comparing...' : 'Apply & Re-Compare'}
                  </Button>
                </div>
              </div>

              {showAddReq && (
                <Card>
                  <CardContent className="pt-4 space-y-3">
                    <div className="grid gap-3 sm:grid-cols-2">
                      <select
                        value={newReqCategory}
                        onChange={(e) => setNewReqCategory(e.target.value as RequirementCategory)}
                        className="h-10 rounded-lg border border-border bg-surface px-3 text-sm"
                      >
                        {CATEGORIES.map((c) => (
                          <option key={c} value={c}>
                            {c.replaceAll('_', ' ')}
                          </option>
                        ))}
                      </select>
                      <Input
                        placeholder="Target (e.g., Methodology or min:1500,max:2500)"
                        value={newReqExpected}
                        onChange={(e) => setNewReqExpected(e.target.value)}
                      />
                    </div>
                    <Input
                      placeholder="Requirement title"
                      value={newReqTitle}
                      onChange={(e) => setNewReqTitle(e.target.value)}
                    />
                    <Textarea
                      placeholder="Requirement description..."
                      value={newReqDesc}
                      onChange={(e) => setNewReqDesc(e.target.value)}
                    />
                    <div className="flex justify-end gap-2">
                      <Button variant="outline" size="sm" onClick={() => setShowAddReq(false)}>
                        Cancel
                      </Button>
                      <Button
                        size="sm"
                        disabled={!newReqTitle.trim() || !newReqDesc.trim()}
                        onClick={() => addReqMutation.mutate()}
                      >
                        Save
                      </Button>
                    </div>
                  </CardContent>
                </Card>
              )}

              <div className="space-y-2.5">
                {requirements.map((item) => (
                  <div
                    key={item.id}
                    className="rounded-xl border border-border bg-surface p-3.5 flex items-start justify-between gap-3"
                  >
                    <div className="space-y-1">
                      <div className="flex items-center gap-2 flex-wrap">
                        <Badge variant="default" className="font-mono text-[11px]">
                          {item.category.replaceAll('_', ' ')}
                        </Badge>
                        <span className="text-sm font-semibold">{item.title}</span>
                        {item.expectedValue && (
                          <Badge variant="roadmap" className="font-mono text-[11px]">
                            {item.expectedValue}
                          </Badge>
                        )}
                      </div>
                      <p className="text-xs text-muted-foreground">{item.description}</p>
                    </div>
                    <Button
                      variant="ghost"
                      size="icon"
                      aria-label={`Delete ${item.title}`}
                      onClick={() => deleteReqMutation.mutate(item.id)}
                    >
                      <Trash2 className="h-4 w-4 text-muted-foreground hover:text-rose-600" />
                    </Button>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* TAB 3: CITATIONS */}
          {activeTab === 'citations' && (
            <div className="space-y-4">
              <Card>
                <CardContent className="pt-5 flex flex-wrap items-end gap-3">
                  <div className="space-y-1">
                    <Label>Style</Label>
                    <select
                      value={citationStyle}
                      onChange={(e) => setCitationStyle(e.target.value as CitationStyle)}
                      className="h-10 rounded-lg border border-border bg-surface px-3 text-sm"
                    >
                      <option value="APA_7">APA 7</option>
                      <option value="MLA_9">MLA 9</option>
                      <option value="IEEE">IEEE</option>
                      <option value="HARVARD">Harvard</option>
                    </select>
                  </div>
                  {citationStyle === 'HARVARD' && (
                    <Input
                      value={harvardVariant}
                      onChange={(e) => setHarvardVariant(e.target.value)}
                      placeholder="Harvard variant"
                      className="max-w-xs"
                    />
                  )}
                  <Button onClick={() => citationMutation.mutate()} disabled={citationMutation.isPending}>
                    {citationMutation.isPending ? 'Checking...' : 'Check Citations'}
                  </Button>
                </CardContent>
              </Card>

              {citationChecks[0] && (
                <Card>
                  <CardHeader>
                    <CardTitle className="text-base">
                      {citationChecks[0].inTextCount} in-text · {citationChecks[0].referenceCount} references ·{' '}
                      {citationChecks[0].issueCount} issue(s)
                    </CardTitle>
                    <CardDescription>{citationChecks[0].disclaimerText}</CardDescription>
                  </CardHeader>
                  <CardContent className="space-y-2.5">
                    {citationChecks[0].issues.length === 0 ? (
                      <p className="text-sm text-emerald-700 dark:text-emerald-400 flex items-center gap-2">
                        <CheckCircle2 className="h-4 w-4" /> No citation mismatches detected.
                      </p>
                    ) : (
                      citationChecks[0].issues.map((i, idx) => (
                        <div key={idx} className="rounded-lg border border-border p-3 text-xs space-y-1">
                          <Badge variant="partial">{i.type.replaceAll('_', ' ')}</Badge>
                          <p className="text-sm">{i.message}</p>
                          <p className="text-muted-foreground">Suggested fix: {i.suggestedFix}</p>
                        </div>
                      ))
                    )}
                  </CardContent>
                </Card>
              )}
            </div>
          )}

          {/* TAB 4: AUTHORIZED SIMILARITY */}
          {activeTab === 'similarity' && (
            <div className="space-y-4">
              <Card>
                <CardHeader>
                  <CardTitle className="text-base">Authorized Similarity Check</CardTitle>
                  <CardDescription>
                    Compares your submission against your workspace files and authorized sources you
                    add below. Similarity is not automatically plagiarism.
                  </CardDescription>
                </CardHeader>
                <CardContent className="space-y-3">
                  <div className="grid gap-2 sm:grid-cols-2">
                    <Input
                      placeholder="Authorized source title"
                      value={corpusTitle}
                      onChange={(e) => setCorpusTitle(e.target.value)}
                    />
                    <Input
                      placeholder="Source label (e.g., Lecture Notes)"
                      value={corpusLabel}
                      onChange={(e) => setCorpusLabel(e.target.value)}
                    />
                  </div>
                  <Textarea
                    placeholder="Paste authorized source text (20+ characters)..."
                    value={corpusText}
                    onChange={(e) => setCorpusText(e.target.value)}
                  />
                  <div className="flex flex-wrap justify-between gap-2">
                    <Button
                      variant="outline"
                      size="sm"
                      disabled={corpusText.trim().length < 20 || !corpusTitle.trim()}
                      onClick={() => addCorpusMutation.mutate()}
                    >
                      <Plus className="h-3.5 w-3.5" /> Add Authorized Source ({corpus.length})
                    </Button>
                    <Button onClick={() => similarityMutation.mutate()} disabled={similarityMutation.isPending}>
                      {similarityMutation.isPending ? 'Checking...' : 'Run Similarity Check'}
                    </Button>
                  </div>
                </CardContent>
              </Card>

              {similarityChecks[0] && (
                <Card>
                  <CardHeader>
                    <CardTitle className="text-base">
                      Overall Similarity: {similarityChecks[0].overallSimilarityPercent}%
                    </CardTitle>
                    <CardDescription>{similarityChecks[0].scopeDescription}</CardDescription>
                  </CardHeader>
                  <CardContent className="space-y-2.5 text-xs">
                    <Alert variant="warning">{similarityChecks[0].disclaimerText}</Alert>
                    {similarityChecks[0].matches.map((m, idx) => (
                      <div key={idx} className="rounded-lg border border-border p-3 space-y-1">
                        <div className="flex justify-between">
                          <Badge variant={m.matchType === 'EXACT' ? 'notMet' : 'partial'}>
                            {m.matchType} ({m.passageSimilarityPercent}%)
                          </Badge>
                          <span className="font-medium">{m.matchedSourceTitle}</span>
                        </div>
                        <p>&ldquo;{m.submissionExcerpt}&rdquo;</p>
                      </div>
                    ))}
                  </CardContent>
                </Card>
              )}
            </div>
          )}

          {/* TAB 5: VERSION HISTORY & AI SIGNALS */}
          {activeTab === 'history' && (
            <div className="grid gap-5 lg:grid-cols-2 items-start">
              <Card>
                <CardHeader>
                  <CardTitle className="text-base">Version Timeline &amp; Diff</CardTitle>
                  <CardDescription>
                    {timeline?.authorshipDisclaimer ?? 'Track upload versions and revision notes.'}
                  </CardDescription>
                </CardHeader>
                <CardContent className="space-y-3">
                  {timeline && timeline.versions.length >= 2 && (
                    <div className="flex flex-wrap gap-2">
                      <select
                        value={fromDocId}
                        onChange={(e) => setFromDocId(e.target.value)}
                        className="h-9 rounded-lg border border-border bg-surface px-2 text-xs"
                      >
                        <option value="">From version</option>
                        {timeline.versions.map((v) => (
                          <option key={v.documentId} value={v.documentId}>
                            v{v.versionNumber}
                          </option>
                        ))}
                      </select>
                      <select
                        value={toDocId}
                        onChange={(e) => setToDocId(e.target.value)}
                        className="h-9 rounded-lg border border-border bg-surface px-2 text-xs"
                      >
                        <option value="">To version</option>
                        {timeline.versions.map((v) => (
                          <option key={v.documentId} value={v.documentId}>
                            v{v.versionNumber}
                          </option>
                        ))}
                      </select>
                      <Button
                        size="sm"
                        variant="outline"
                        disabled={!fromDocId || !toDocId}
                        onClick={() => compareVersionsMutation.mutate()}
                      >
                        Compare
                      </Button>
                    </div>
                  )}
                  {diffResult && <Alert variant="info">{diffResult.summary}</Alert>}
                  {timeline && timeline.versions.length > 0 && (
                    <div className="flex gap-2">
                      <Input
                        placeholder="Add revision note on latest version..."
                        value={noteText}
                        onChange={(e) => setNoteText(e.target.value)}
                      />
                      <Button
                        size="sm"
                        disabled={noteText.trim().length < 2}
                        onClick={() => addNoteMutation.mutate()}
                      >
                        Save
                      </Button>
                    </div>
                  )}
                  <div className="space-y-2">
                    {timeline?.versions.map((v) => (
                      <div key={v.documentId} className="rounded-lg border border-border p-3 text-xs space-y-1">
                        <div className="flex justify-between font-medium">
                          <span>v{v.versionNumber} · {v.originalFilename}</span>
                          <span className="font-mono text-muted-foreground">{formatDate(v.uploadedAt)}</span>
                        </div>
                        <p className="text-muted-foreground">{v.changeSummary}</p>
                      </div>
                    ))}
                  </div>
                </CardContent>
              </Card>

              <Card>
                <CardHeader>
                  <CardTitle className="text-base flex items-center gap-2">
                    <Sparkles className="h-4 w-4 text-primary" />
                    Experimental AI-Writing Signals
                  </CardTitle>
                  <CardDescription>
                    Opt-in only. Displays Unavailable rather than generating fake scores.
                  </CardDescription>
                </CardHeader>
                <CardContent className="space-y-3">
                  <Button variant="secondary" size="sm" onClick={() => aiMutation.mutate()}>
                    Check Status
                  </Button>
                  {aiResponse && (
                    <Alert variant="warning">
                      <strong>{aiResponse.status}:</strong> {aiResponse.message}
                    </Alert>
                  )}
                </CardContent>
              </Card>
            </div>
          )}
        </>
      )}
    </div>
  );
}
