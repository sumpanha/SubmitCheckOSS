import * as React from 'react';
import { cn } from '@/lib/utils';

export function Alert({
  variant = 'info',
  className,
  children,
}: {
  variant?: 'info' | 'error' | 'warning' | 'success';
  className?: string;
  children: React.ReactNode;
}) {
  const styles = {
    info: 'border-border bg-surface-muted/70 text-foreground',
    error:
      'border-rose-300 bg-rose-50 text-rose-900 dark:border-rose-800 dark:bg-rose-950/40 dark:text-rose-200',
    warning:
      'border-amber-300 bg-amber-50 text-amber-900 dark:border-amber-800 dark:bg-amber-950/40 dark:text-amber-200',
    success:
      'border-emerald-300 bg-emerald-50 text-emerald-900 dark:border-emerald-800 dark:bg-emerald-950/40 dark:text-emerald-200',
  }[variant];

  return (
    <div role="alert" className={cn('rounded-lg border px-4 py-3 text-sm', styles, className)}>
      {children}
    </div>
  );
}
