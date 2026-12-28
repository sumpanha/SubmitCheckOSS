import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { ArrowRight, Download, FileText } from 'lucide-react';
import { api } from '@/lib/api';
import { formatDate } from '@/lib/utils';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';

export function ReportsPage() {
  const { data: reports = [], isLoading } = useQuery({
    queryKey: ['reports'],
    queryFn: () => api.listReports(),
  });

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">Analysis Reports</h1>
        <p className="text-sm text-muted-foreground mt-1">
          Inspect past requirement checks or export explainable Markdown and JSON reports.
        </p>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Generated Reports</CardTitle>
          <CardDescription>
            Every report preserves the exact findings, evidence citations, and disclaimer from its
            run.
          </CardDescription>
        </CardHeader>
        <CardContent>
          {isLoading ? (
            <p className="text-sm text-muted-foreground py-4">Loading reports...</p>
          ) : reports.length === 0 ? (
            <div className="py-10 text-center space-y-2">
              <FileText className="h-8 w-8 mx-auto text-muted-foreground" />
              <p className="text-sm font-medium">No reports generated yet</p>
              <p className="text-xs text-muted-foreground">
                Upload File A and File B in an assignment workspace to run your first check.
              </p>
            </div>
          ) : (
            <div className="divide-y divide-border">
              {reports.map((r) => (
                <div
                  key={r.id}
                  className="py-4 flex flex-col md:flex-row md:items-center justify-between gap-3"
                >
                  <div className="space-y-1">
                    <div className="flex items-center gap-2 flex-wrap">
                      <span className="font-medium text-sm">{r.assignmentTitle}</span>
                      <Badge variant="default" className="font-mono text-[11px]">
                        {r.submissionFilename}
                      </Badge>
                    </div>
                    <p className="text-xs text-muted-foreground font-mono">
                      {formatDate(r.startedAt)} · {r.metCount} met · {r.partiallyMetCount} partial ·{' '}
                      {r.notMetCount} not met · {r.manualReviewCount} manual review
                    </p>
                  </div>
                  <div className="flex flex-wrap items-center gap-2">
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => api.downloadReport(r.id, 'markdown')}
                    >
                      <Download className="h-3.5 w-3.5" />
                      .md
                    </Button>
                    <Button
                      variant="outline"
                      size="sm"
                      onClick={() => api.downloadReport(r.id, 'json')}
                    >
                      <Download className="h-3.5 w-3.5" />
                      .json
                    </Button>
                    <Link to={`/assignments/${r.assignmentId}/results/${r.id}`}>
                      <Button size="sm">
                        View
                        <ArrowRight className="h-3.5 w-3.5" />
                      </Button>
                    </Link>
                  </div>
                </div>
              ))}
            </div>
          )}
        </CardContent>
      </Card>
    </div>
  );
}
