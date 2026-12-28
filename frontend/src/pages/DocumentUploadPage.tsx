import { useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowRight, FileCheck2, FileUp, Trash2 } from 'lucide-react';
import { api, ApiError } from '@/lib/api';
import { formatBytes } from '@/lib/utils';
import type { DocumentDto, DocumentRole } from '@/types/api';
import { AssignmentWorkflowNav } from '@/components/assignments/AssignmentWorkflowNav';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { Alert } from '@/components/ui/alert';

export function DocumentUploadPage() {
  const { id: assignmentId } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [uploadError, setUploadError] = useState<string | null>(null);

  const { data: assignment } = useQuery({
    queryKey: ['assignment', assignmentId],
    queryFn: () => api.getAssignment(assignmentId!),
    enabled: !!assignmentId,
  });

  const { data: documents = [], isLoading } = useQuery({
    queryKey: ['documents', assignmentId],
    queryFn: () => api.listDocuments(assignmentId!),
    enabled: !!assignmentId,
  });

  const uploadMutation = useMutation({
    mutationFn: ({ role, file }: { role: DocumentRole; file: File }) =>
      api.uploadDocument(assignmentId!, role, file),
    onSuccess: () => {
      setUploadError(null);
      void queryClient.invalidateQueries({ queryKey: ['documents', assignmentId] });
      void queryClient.invalidateQueries({ queryKey: ['assignment', assignmentId] });
    },
    onError: (err) => {
      setUploadError(err instanceof ApiError ? err.message : 'File upload failed.');
    },
  });

  const deleteMutation = useMutation({
    mutationFn: (docId: string) => api.deleteDocument(assignmentId!, docId),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['documents', assignmentId] });
    },
  });

  const extractMutation = useMutation({
    mutationFn: () => api.extractRequirements(assignmentId!),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['requirements', assignmentId] });
      navigate(`/assignments/${assignmentId}/requirements`);
    },
    onError: (err) => {
      setUploadError(err instanceof ApiError ? err.message : 'Requirement extraction failed.');
    },
  });

  const quickCompareMutation = useMutation({
    mutationFn: async () => {
      await api.extractRequirements(assignmentId!);
      await api.confirmRequirements(assignmentId!);
      return api.runAnalysis(assignmentId!, subDocs[0]?.id);
    },
    onSuccess: (detail) => {
      setUploadError(null);
      void queryClient.invalidateQueries({ queryKey: ['requirements', assignmentId] });
      void queryClient.invalidateQueries({ queryKey: ['analyses', assignmentId] });
      void queryClient.invalidateQueries({ queryKey: ['dashboard'] });
      navigate(`/assignments/${assignmentId}/results/${detail.run.id}`);
    },
    onError: (err) => {
      setUploadError(err instanceof ApiError ? err.message : 'Quick comparison failed.');
    },
  });

  const reqDocs = documents.filter((d) => d.documentRole === 'REQUIREMENT');
  const subDocs = documents.filter((d) => d.documentRole === 'SUBMISSION');

  const handleFileChange = (role: DocumentRole, files: FileList | null) => {
    const file = files?.[0];
    if (!file) return;
    uploadMutation.mutate({ role, file });
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">
          {assignment?.title ?? 'Document Upload'}
        </h1>
        <p className="text-sm text-muted-foreground mt-1">
          Upload File A (your lecturer&apos;s assignment brief) and File B (your completed draft).
        </p>
      </div>

      {assignmentId && <AssignmentWorkflowNav assignmentId={assignmentId} activeStep="upload" />}

      {uploadError && <Alert variant="error">{uploadError}</Alert>}

      <div className="grid gap-6 lg:grid-cols-2">
        <UploadColumn
          title="File A — Assignment Requirements"
          description="Upload the lecturer brief, rubric, or assignment prompt (PDF, DOCX, or TXT)."
          accept=".pdf,.docx,.txt"
          role="REQUIREMENT"
          documents={reqDocs}
          uploading={uploadMutation.isPending}
          onUpload={(files) => handleFileChange('REQUIREMENT', files)}
          onDelete={(docId) => deleteMutation.mutate(docId)}
        />

        <UploadColumn
          title="File B — Student Submission"
          description="Upload your completed report, slide deck, or presentation recording (PDF, DOCX, PPTX, TXT, or MP4)."
          accept=".pdf,.docx,.pptx,.txt,.mp4"
          role="SUBMISSION"
          documents={subDocs}
          uploading={uploadMutation.isPending}
          onUpload={(files) => handleFileChange('SUBMISSION', files)}
          onDelete={(docId) => deleteMutation.mutate(docId)}
        />
      </div>

      <Card>
        <CardContent className="pt-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
          <div className="text-sm">
            <p className="font-medium">Ready to review extracted requirements?</p>
            <p className="text-xs text-muted-foreground">
              {reqDocs.length > 0
                ? 'SubmitCheck will parse File A so you can review and edit every requirement before checking your submission.'
                : 'Upload File A first (or proceed to add requirements manually).'}
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            {reqDocs.length > 0 && subDocs.length > 0 && (
              <Button
                onClick={() => quickCompareMutation.mutate()}
                disabled={quickCompareMutation.isPending || extractMutation.isPending || isLoading}
              >
                {quickCompareMutation.isPending
                  ? 'Extracting & comparing...'
                  : '1-Click Extract & Compare Now'}
                <ArrowRight className="h-4 w-4" />
              </Button>
            )}
            {reqDocs.length > 0 && (
              <Button
                variant={subDocs.length > 0 ? 'secondary' : 'default'}
                onClick={() => extractMutation.mutate()}
                disabled={extractMutation.isPending || quickCompareMutation.isPending || isLoading}
              >
                {extractMutation.isPending
                  ? 'Extracting requirements...'
                  : 'Review & Edit Requirements First'}
                <ArrowRight className="h-4 w-4" />
              </Button>
            )}
            <Button
              variant="outline"
              onClick={() => navigate(`/assignments/${assignmentId}/requirements`)}
            >
              Manual Requirements
            </Button>
          </div>
        </CardContent>
      </Card>
    </div>
  );
}

function UploadColumn({
  title,
  description,
  accept,
  role,
  documents,
  uploading,
  onUpload,
  onDelete,
}: {
  title: string;
  description: string;
  accept: string;
  role: DocumentRole;
  documents: DocumentDto[];
  uploading: boolean;
  onUpload: (files: FileList | null) => void;
  onDelete: (id: string) => void;
}) {
  return (
    <Card>
      <CardHeader>
        <CardTitle>{title}</CardTitle>
        <CardDescription>{description}</CardDescription>
      </CardHeader>
      <CardContent className="space-y-4">
        <label className="flex flex-col items-center justify-center rounded-lg border-2 border-dashed border-border bg-surface-muted/40 px-4 py-8 text-center cursor-pointer hover:border-primary/60 transition-colors">
          <FileUp className="h-6 w-6 text-muted-foreground mb-2" />
          <span className="text-sm font-medium">
            {uploading ? 'Uploading and validating...' : 'Choose a file to upload'}
          </span>
          <span className="text-xs text-muted-foreground mt-1 font-mono">
            Accepted: {accept}
          </span>
          <input
            type="file"
            accept={accept}
            disabled={uploading}
            aria-label={`Upload ${role.toLowerCase()} file`}
            className="sr-only"
            onChange={(e) => {
              onUpload(e.target.files);
              e.target.value = '';
            }}
          />
        </label>

        {documents.length > 0 && (
          <div className="space-y-2.5">
            {documents.map((doc) => (
              <div
                key={doc.id}
                className="rounded-lg border border-border p-3 flex items-start justify-between gap-3"
              >
                <div className="min-w-0 space-y-1">
                  <div className="flex items-center gap-2 flex-wrap">
                    <FileCheck2 className="h-4 w-4 text-primary shrink-0" />
                    <span className="text-sm font-medium truncate">{doc.originalFilename}</span>
                    <Badge variant="default" className="font-mono text-[11px]">
                      {doc.fileFormat}
                    </Badge>
                    <Badge variant={doc.parseStatus === 'PARSED' ? 'met' : 'notMet'}>
                      {doc.parseStatus}
                    </Badge>
                  </div>
                  <p className="text-xs text-muted-foreground font-mono">
                    v{doc.versionNumber} · {formatBytes(doc.fileSizeBytes)}
                    {doc.wordCount != null ? ` · ${doc.wordCount} words` : ''}
                    {doc.pageCount != null ? ` · ${doc.pageCount} pg/slides` : ''}
                    {doc.referenceCount != null && doc.referenceCount > 0
                      ? ` · ${doc.referenceCount} refs`
                      : ''}
                  </p>
                  {doc.parseError && <p className="text-xs text-rose-600">{doc.parseError}</p>}
                </div>
                <Button
                  variant="ghost"
                  size="icon"
                  aria-label={`Delete ${doc.originalFilename}`}
                  onClick={() => onDelete(doc.id)}
                >
                  <Trash2 className="h-4 w-4 text-muted-foreground hover:text-rose-600" />
                </Button>
              </div>
            ))}
          </div>
        )}
      </CardContent>
    </Card>
  );
}
