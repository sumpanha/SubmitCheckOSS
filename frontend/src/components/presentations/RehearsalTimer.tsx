import { useEffect, useState } from 'react';
import { Pause, Play, RotateCcw, Timer } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Badge } from '@/components/ui/badge';

export function RehearsalTimer({
  label,
  targetSeconds,
}: {
  label: string;
  targetSeconds: number;
}) {
  const [elapsed, setElapsed] = useState(0);
  const [running, setRunning] = useState(false);

  useEffect(() => {
    setElapsed(0);
    setRunning(false);
  }, [targetSeconds, label]);

  useEffect(() => {
    if (!running) return;
    const id = window.setInterval(() => {
      setElapsed((prev) => prev + 1);
    }, 1000);
    return () => window.clearInterval(id);
  }, [running]);

  const remaining = targetSeconds - elapsed;
  const overtime = remaining < 0;
  const pct = Math.min(100, Math.round((elapsed / Math.max(1, targetSeconds)) * 100));

  const formatSec = (sec: number) => {
    const abs = Math.abs(sec);
    const m = Math.floor(abs / 60);
    const s = abs % 60;
    return `${sec < 0 ? '-' : ''}${m}:${s.toString().padStart(2, '0')}`;
  };

  const statusBadge = overtime ? (
    <Badge variant="notMet">Overtime ({formatSec(remaining)})</Badge>
  ) : remaining <= 30 && elapsed > 0 ? (
    <Badge variant="partial">Wrap up soon</Badge>
  ) : running ? (
    <Badge variant="met">Rehearsing</Badge>
  ) : (
    <Badge variant="default">Ready</Badge>
  );

  return (
    <div className="rounded-xl border border-border bg-surface p-4 space-y-3">
      <div className="flex items-center justify-between gap-2 flex-wrap">
        <div className="flex items-center gap-2 text-sm font-medium">
          <Timer className="h-4 w-4 text-primary" />
          <span className="truncate">{label}</span>
        </div>
        {statusBadge}
      </div>

      <div className="flex items-baseline justify-between font-mono">
        <span className="text-3xl font-bold tracking-tight">
          {overtime ? `+${formatSec(Math.abs(remaining))}` : formatSec(remaining)}
        </span>
        <span className="text-xs text-muted-foreground">
          Elapsed {formatSec(elapsed)} / Target {formatSec(targetSeconds)}
        </span>
      </div>

      <div className="h-2 w-full rounded-full bg-surface-muted overflow-hidden">
        <div
          className={`h-full transition-all ${
            overtime ? 'bg-rose-600' : remaining <= 30 && elapsed > 0 ? 'bg-amber-500' : 'bg-primary'
          }`}
          style={{ width: `${pct}%` }}
        />
      </div>

      <div className="flex items-center gap-2">
        <Button
          size="sm"
          variant={running ? 'secondary' : 'default'}
          onClick={() => setRunning((r) => !r)}
        >
          {running ? <Pause className="h-3.5 w-3.5" /> : <Play className="h-3.5 w-3.5" />}
          {running ? 'Pause' : 'Start Rehearsal'}
        </Button>
        <Button
          size="sm"
          variant="outline"
          onClick={() => {
            setRunning(false);
            setElapsed(0);
          }}
        >
          <RotateCcw className="h-3.5 w-3.5" />
          Reset
        </Button>
      </div>
    </div>
  );
}
