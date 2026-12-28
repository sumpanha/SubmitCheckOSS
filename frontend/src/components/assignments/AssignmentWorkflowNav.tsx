import { Link } from 'react-router-dom';
import {
  CheckCircle2,
  FileSearch,
  FileUp,
  ShieldCheck,
  SplitSquareHorizontal,
} from 'lucide-react';
import { cn } from '@/lib/utils';

const steps = [
  { key: 'upload', label: '1. Upload Files', icon: FileUp },
  { key: 'requirements', label: '2. Review Requirements', icon: FileSearch },
  { key: 'analysis', label: '3. Run Analysis', icon: CheckCircle2 },
  { key: 'results', label: '4. Split-View Results', icon: SplitSquareHorizontal },
  { key: 'quality', label: '5. Quality & History', icon: ShieldCheck },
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
  return (
    <nav
      aria-label="Assignment workflow steps"
      className="flex flex-wrap gap-2 border-b border-border pb-4"
    >
      {steps.map((step) => {
        const Icon = step.icon;
        const isActive = step.key === activeStep;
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
              'inline-flex items-center gap-2 rounded-lg border px-3 py-1.5 text-sm font-medium transition-colors',
              isActive
                ? 'border-primary bg-primary text-primary-foreground'
                : 'border-border bg-surface text-muted-foreground hover:text-foreground hover:bg-surface-muted'
            )}
          >
            <Icon className="h-3.5 w-3.5" />
            {step.label}
          </Link>
        );
      })}
    </nav>
  );
}
