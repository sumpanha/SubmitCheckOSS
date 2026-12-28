import { Link } from 'react-router-dom';
import {
  ArrowLeft,
  CheckCircle2,
  FileSearch,
  FileUp,
  ShieldCheck,
  SplitSquareHorizontal,
} from 'lucide-react';
import { cn } from '@/lib/utils';

const steps = [
  { key: 'upload', num: 1, label: 'Upload File A & B', icon: FileUp },
  { key: 'requirements', num: 2, label: 'Review Requirements', icon: FileSearch },
  { key: 'analysis', num: 3, label: 'Run Comparison', icon: CheckCircle2 },
  { key: 'results', num: 4, label: 'Split-View Results', icon: SplitSquareHorizontal },
  { key: 'quality', num: 5, label: 'Citations & History', icon: ShieldCheck },
] as const;

export function AssignmentWorkflowNav({
  assignmentId,
  activeStep,
  latestAnalysisId,
}: {
  assignmentId: string;
  activeStep: 'upload' | 'requirements' | 'analysis' | 'results' | 'quality';
  latestAnalysisId?: string;
}) {
  const activeIdx = steps.findIndex((s) => s.key === activeStep);

  return (
    <div className="space-y-3 border-b border-border pb-4">
      <Link
        to="/assignments"
        className="inline-flex items-center gap-1.5 text-xs font-medium text-muted-foreground hover:text-foreground transition-colors"
      >
        <ArrowLeft className="h-3.5 w-3.5" />
        Back to All Assignments
      </Link>

      <nav
        aria-label="Assignment workflow steps"
        className="grid gap-2 grid-cols-2 sm:grid-cols-3 lg:grid-cols-5"
      >
        {steps.map((step, idx) => {
          const Icon = step.icon;
          const isActive = step.key === activeStep;
          const isPast = idx < activeIdx;
          const href =
            step.key === 'results'
              ? latestAnalysisId
                ? `/assignments/${assignmentId}/results/${latestAnalysisId}`
                : `/assignments/${assignmentId}/analysis`
              : `/assignments/${assignmentId}/${step.key}`;

          return (
            <Link
              key={step.key}
              to={href}
              className={cn(
                'flex items-center gap-2.5 rounded-lg border px-3 py-2 text-xs sm:text-sm font-medium transition-colors',
                isActive
                  ? 'border-primary bg-primary text-primary-foreground shadow-xs'
                  : isPast
                    ? 'border-emerald-300/70 bg-emerald-50/50 text-foreground dark:border-emerald-800/70 dark:bg-emerald-950/30 hover:bg-surface-muted'
                    : 'border-border bg-surface text-muted-foreground hover:text-foreground hover:bg-surface-muted'
              )}
            >
              <span
                className={cn(
                  'h-5 w-5 rounded-full text-[11px] font-mono flex items-center justify-center shrink-0',
                  isActive
                    ? 'bg-white/20 text-primary-foreground'
                    : isPast
                      ? 'bg-emerald-600 text-white'
                      : 'bg-surface-muted text-muted-foreground'
                )}
              >
                {step.num}
              </span>
              <Icon className="h-3.5 w-3.5 shrink-0 hidden sm:block" />
              <span className="truncate">{step.label}</span>
            </Link>
          );
        })}
      </nav>
    </div>
  );
}
