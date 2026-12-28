import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  FileCheck2,
  FileSearch,
  FileUp,
  History,
  Plus,
  Search,
  ShieldCheck,
  Trash2,
} from 'lucide-react';
import { api, ApiError } from '@/lib/api';
import { formatDate } from '@/lib/utils';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { Badge } from '@/components/ui/badge';
import { Alert } from '@/components/ui/alert';

export function AssignmentsPage() {
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [quickTitle, setQuickTitle] = useState('');
  const [quickCourse, setQuickCourse] = useState('');
  const [search, setSearch] = useState('');
  const [error, setError] = useState<string | null>(null);

  const { data: assignments = [], isLoading } = useQuery({
    queryKey: ['assignments'],
    queryFn: () => api.listAssignments(),
  });

  const quickCreateMutation = useMutation({
    mutationFn: () =>
      api.createAssignment({
        title: quickTitle.trim(),
        courseCode: quickCourse.trim() || undefined,
      }),
    onSuccess: (created) => {
      setError(null);
      setQuickTitle('');
      setQuickCourse('');
      void queryClient.invalidateQueries({ queryKey: ['assignments'] });
      void queryClient.invalidateQueries({ queryKey: ['dashboard'] });
      navigate(`/assignments/${created.id}/upload`);
    },
    onError: (err) => setError(err instanceof ApiError ? err.message : 'Could not create assignment.'),
  });

  const deleteMutation = useMutation({
    mutationFn: (id: string) => api.deleteAssignment(id),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['assignments'] });
      void queryClient.invalidateQueries({ queryKey: ['dashboard'] });
    },
  });

  const filtered = assignments.filter((a) => {
    if (!search.trim()) return true;
    const q = search.toLowerCase();
    return (
      a.title.toLowerCase().includes(q) ||
      (a.courseCode?.toLowerCase().includes(q) ?? false)
    );
  });

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">File Checker &amp; Assignments</h1>
          <p className="text-sm text-muted-foreground mt-1">
            Compare your university assignment brief (File A) against your draft (File B) and jump
            straight to any step.
          </p>
        </div>
        <Link to="/assignments/new">
          <Button variant="outline" size="sm">
            <Plus className="h-3.5 w-3.5" />
            Full Details Form
          </Button>
        </Link>
      </div>

      {error && <Alert variant="error">{error}</Alert>}

      {/* 1-Click Quick Start File Checker */}
      <Card className="border-primary/30">
        <CardHeader className="pb-3">
          <CardTitle className="text-base">Quick Start a File Check</CardTitle>
          <CardDescription>
            Give your assignment a name to immediately upload File A (Requirements) and File B
            (Your Draft).
          </CardDescription>
        </CardHeader>
        <CardContent>
          <form
            className="flex flex-col sm:flex-row gap-2.5"
            onSubmit={(e) => {
              e.preventDefault();
              if (quickTitle.trim().length >= 2) quickCreateMutation.mutate();
            }}
          >
            <Input
              placeholder="Assignment name (e.g., Software Engineering Final Report)"
              value={quickTitle}
              onChange={(e) => setQuickTitle(e.target.value)}
              className="flex-1"
            />
            <Input
              placeholder="Course (e.g., CS301)"
              value={quickCourse}
              onChange={(e) => setQuickCourse(e.target.value)}
              className="sm:w-40"
            />
            <Button
              type="submit"
              disabled={quickTitle.trim().length < 2 || quickCreateMutation.isPending}
            >
              <FileUp className="h-4 w-4" />
              {quickCreateMutation.isPending ? 'Opening...' : 'Start File Check'}
            </Button>
          </form>
        </CardContent>
      </Card>

      {/* Search Bar */}
      <div className="relative max-w-md">
        <Search className="h-4 w-4 text-muted-foreground absolute left-3 top-3" />
        <Input
          placeholder="Search assignments by title or course code..."
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          className="pl-9"
        />
      </div>

      {/* Assignment Cards */}
      {isLoading ? (
        <p className="text-sm text-muted-foreground">Loading your assignments...</p>
      ) : filtered.length === 0 ? (
        <Card>
          <CardContent className="py-12 text-center space-y-2">
            <FileCheck2 className="h-8 w-8 mx-auto text-muted-foreground" />
            <p className="text-sm font-medium">
              {assignments.length === 0
                ? 'No assignments yet — start one above in 5 seconds'
                : 'No assignments match your search'}
            </p>
          </CardContent>
        </Card>
      ) : (
        <div className="grid gap-4 md:grid-cols-2">
          {filtered.map((a) => (
            <Card key={a.id} className="flex flex-col justify-between">
              <CardHeader className="pb-3">
                <div className="flex items-start justify-between gap-2">
                  <div className="space-y-1 min-w-0">
                    <div className="flex items-center gap-2 flex-wrap">
                      <CardTitle className="text-base truncate">{a.title}</CardTitle>
                      {a.courseCode && (
                        <Badge variant="default" className="font-mono text-[11px]">
                          {a.courseCode}
                        </Badge>
                      )}
                    </div>
                    <CardDescription className="text-xs">
                      Due: {formatDate(a.dueDate)} · Updated {formatDate(a.updatedAt)}
                    </CardDescription>
                  </div>
                  <div className="flex items-center gap-1 shrink-0">
                    <Badge
                      variant={
                        a.status === 'ANALYZED'
                          ? 'met'
                          : a.status === 'REQUIREMENTS_REVIEW'
                            ? 'partial'
                            : 'default'
                      }
                    >
                      {a.status.replaceAll('_', ' ')}
                    </Badge>
                    <Button
                      variant="ghost"
                      size="icon"
                      className="h-7 w-7"
                      aria-label={`Delete ${a.title}`}
                      onClick={() => {
                        if (window.confirm(`Delete "${a.title}" and all uploaded files?`)) {
                          deleteMutation.mutate(a.id);
                        }
                      }}
                    >
                      <Trash2 className="h-3.5 w-3.5 text-muted-foreground hover:text-rose-600" />
                    </Button>
                  </div>
                </div>
              </CardHeader>

              <CardContent className="pt-0">
                <div className="flex flex-wrap gap-1.5 pt-2 border-t border-border">
                  <Link to={`/assignments/${a.id}/upload`}>
                    <Button variant="secondary" size="sm">
                      <FileUp className="h-3.5 w-3.5" />
                      Upload Files
                    </Button>
                  </Link>
                  <Link to={`/assignments/${a.id}/requirements`}>
                    <Button variant="outline" size="sm">
                      <FileSearch className="h-3.5 w-3.5" />
                      Requirements
                    </Button>
                  </Link>
                  <Link to={`/assignments/${a.id}/analysis`}>
                    <Button variant="outline" size="sm">
                      <FileCheck2 className="h-3.5 w-3.5" />
                      Compare
                    </Button>
                  </Link>
                  <Link to={`/assignments/${a.id}/quality`}>
                    <Button variant="ghost" size="sm">
                      <ShieldCheck className="h-3.5 w-3.5" />
                      Citations &amp; Similarity
                    </Button>
                  </Link>
                  <Link to={`/assignments/${a.id}/history`}>
                    <Button variant="ghost" size="sm">
                      <History className="h-3.5 w-3.5" />
                      History
                    </Button>
                  </Link>
                </div>
              </CardContent>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
