import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { zodResolver } from '@hookform/resolvers/zod';
import { api, ApiError } from '@/lib/api';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Input, Label, Textarea } from '@/components/ui/input';
import { Alert } from '@/components/ui/alert';

const schema = z.object({
  title: z.string().min(2, 'Title must be at least 2 characters').max(255),
  courseCode: z.string().max(64).optional(),
  dueDate: z.string().optional(),
  description: z.string().max(5000).optional(),
});

type FormValues = z.infer<typeof schema>;

export function NewAssignmentPage() {
  const navigate = useNavigate();
  const [error, setError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({ resolver: zodResolver(schema) });

  const onSubmit = async (values: FormValues) => {
    setError(null);
    try {
      const dueDateIso = values.dueDate ? new Date(values.dueDate).toISOString() : null;
      const created = await api.createAssignment({
        title: values.title,
        courseCode: values.courseCode || undefined,
        description: values.description || undefined,
        dueDate: dueDateIso,
      });
      navigate(`/assignments/${created.id}/upload`);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'Could not create assignment.');
    }
  };

  return (
    <div className="max-w-2xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight">New Assignment</h1>
        <p className="text-sm text-muted-foreground mt-1">
          Create a workspace for an assignment, then upload File A (lecturer instructions) and File
          B (your draft).
        </p>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Assignment Details</CardTitle>
          <CardDescription>
            Course metadata helps keep your reports and deadlines organized.
          </CardDescription>
        </CardHeader>
        <CardContent>
          <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
            {error && <Alert variant="error">{error}</Alert>}

            <div className="space-y-1.5">
              <Label htmlFor="title">Assignment title</Label>
              <Input
                id="title"
                placeholder="e.g., Software Engineering Final Report"
                {...register('title')}
              />
              {errors.title && <p className="text-xs text-rose-600">{errors.title.message}</p>}
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <div className="space-y-1.5">
                <Label htmlFor="courseCode">Course code (optional)</Label>
                <Input id="courseCode" placeholder="e.g., CS301" {...register('courseCode')} />
              </div>
              <div className="space-y-1.5">
                <Label htmlFor="dueDate">Submission deadline (optional)</Label>
                <Input id="dueDate" type="datetime-local" {...register('dueDate')} />
              </div>
            </div>

            <div className="space-y-1.5">
              <Label htmlFor="description">Notes (optional)</Label>
              <Textarea
                id="description"
                placeholder="Any extra lecturer guidance or submission instructions..."
                {...register('description')}
              />
            </div>

            <div className="flex items-center justify-end gap-3 pt-2">
              <Button type="button" variant="outline" onClick={() => navigate('/dashboard')}>
                Cancel
              </Button>
              <Button type="submit" disabled={isSubmitting}>
                {isSubmitting ? 'Creating...' : 'Create & Continue to Upload'}
              </Button>
            </div>
          </form>
        </CardContent>
      </Card>
    </div>
  );
}
