import { Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import {
  ArrowRight,
  CheckCircle2,
  Download,
  FileCheck2,
  FileSearch,
  Github,
  Moon,
  ShieldCheck,
  SplitSquareHorizontal,
  Sun,
} from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card';
import { Badge } from '@/components/ui/badge';
import { useTheme } from '@/context/ThemeContext';
import { useAuth } from '@/context/AuthContext';

export function LandingPage() {
  const { theme, toggleTheme } = useTheme();
  const { user } = useAuth();

  return (
    <div className="min-h-screen flex flex-col bg-background text-foreground">
      <header className="border-b border-border bg-surface/90 backdrop-blur-xs sticky top-0 z-20">
        <div className="max-w-6xl mx-auto px-5 h-16 flex items-center justify-between">
          <Link to="/" className="flex items-center gap-2.5 font-semibold tracking-tight">
            <span className="h-8 w-8 rounded-lg bg-primary text-primary-foreground flex items-center justify-center">
              <FileCheck2 className="h-4 w-4" />
            </span>
            <span>SubmitCheck</span>
          </Link>
          <div className="flex items-center gap-2">
            <Button variant="ghost" size="icon" onClick={toggleTheme} aria-label="Toggle theme">
              {theme === 'dark' ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
            </Button>
            {user ? (
              <Link to="/dashboard">
                <Button size="sm">Open Dashboard</Button>
              </Link>
            ) : (
              <>
                <Link to="/login">
                  <Button variant="ghost" size="sm">
                    Sign in
                  </Button>
                </Link>
                <Link to="/register">
                  <Button size="sm">Get started</Button>
                </Link>
              </>
            )}
          </div>
        </div>
      </header>

      <main className="flex-1">
        <section className="max-w-6xl mx-auto px-5 pt-16 pb-14 sm:pt-24 sm:pb-20">
          <motion.div
            initial={{ opacity: 0, y: 10 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.3 }}
            className="max-w-3xl space-y-6"
          >
            <Badge variant="default" className="font-mono">
              Open-Source · MIT Licensed · Provider-Independent Core
            </Badge>
            <h1 className="text-4xl sm:text-5xl font-bold tracking-tight leading-tight">
              Check smarter. Submit confidently.
            </h1>
            <p className="text-lg text-muted-foreground leading-relaxed">
              SubmitCheck compares your lecturer&apos;s assignment brief (<strong>File A</strong>)
              directly against your written report, slides, or media submission (
              <strong>File B</strong>). Review extracted requirements, inspect evidence-linked gaps
              side by side, and export an explainable readiness report before the deadline.
            </p>
            <div className="flex flex-wrap items-center gap-3 pt-2">
              <Link to={user ? '/assignments/new' : '/register'}>
                <Button size="lg">
                  Start checking an assignment
                  <ArrowRight className="h-4 w-4" />
                </Button>
              </Link>
              <Link to="/login">
                <Button variant="outline" size="lg">
                  Sign in to workspace
                </Button>
              </Link>
            </div>
            <p className="text-xs text-muted-foreground pt-1">
              Supports PDF, DOCX, PPTX, TXT, and MP4 validation. Never guarantees grades,
              plagiarism-free status, or AI-authorship certainty.
            </p>
          </motion.div>
        </section>

        <section className="border-y border-border bg-surface/60 py-16">
          <div className="max-w-6xl mx-auto px-5 space-y-10">
            <div className="max-w-2xl space-y-2">
              <h2 className="text-2xl font-semibold tracking-tight">
                How the File Checker workflow works
              </h2>
              <p className="text-sm text-muted-foreground">
                Every check is deterministic, reviewable, and grounded in exact document locations.
              </p>
            </div>
            <div className="grid gap-5 md:grid-cols-3">
              <Card>
                <CardHeader>
                  <FileSearch className="h-5 w-5 text-primary mb-2" />
                  <CardTitle>1. Upload File A &amp; Review Requirements</CardTitle>
                  <CardDescription>
                    Upload your lecturer&apos;s instructions (PDF, DOCX, or TXT). SubmitCheck
                    extracts required sections, word counts, citation styles, reference counts, and
                    rubric items for you to verify and edit.
                  </CardDescription>
                </CardHeader>
              </Card>
              <Card>
                <CardHeader>
                  <SplitSquareHorizontal className="h-5 w-5 text-primary mb-2" />
                  <CardTitle>2. Compare File B Side by Side</CardTitle>
                  <CardDescription>
                    Upload your completed report or deck. Inspect findings across five clear states:
                    Met, Partially met, Not met, Needs manual review, and Unable to determine.
                  </CardDescription>
                </CardHeader>
              </Card>
              <Card>
                <CardHeader>
                  <ShieldCheck className="h-5 w-5 text-primary mb-2" />
                  <CardTitle>3. Coordinate Group Work &amp; Presentations</CardTitle>
                  <CardDescription>
                    Auto-assign presentation roles and speaking time grounded in your document,
                    manage Kanban tasks, rehearse with the built-in timer, and export shareable
                    individual or group plans.
                  </CardDescription>
                </CardHeader>
              </Card>
            </div>
          </div>
        </section>

        <section className="max-w-6xl mx-auto px-5 py-16">
          <div className="grid gap-8 md:grid-cols-2 items-start">
            <div className="space-y-3">
              <h2 className="text-2xl font-semibold tracking-tight">
                Built for academic honesty and privacy
              </h2>
              <p className="text-sm text-muted-foreground leading-relaxed">
                Student manuscripts are private, unpublished work. SubmitCheck runs its core
                parsing and comparison engine locally without shipping documents to third-party AI
                APIs unless you explicitly opt in.
              </p>
            </div>
            <Card>
              <CardContent className="pt-5 space-y-3 text-sm">
                {[
                  'Core requirement checker runs with zero proprietary AI dependencies',
                  'Strict magic-byte and archive validation on PDF, DOCX, PPTX, TXT, and MP4',
                  'Transparent readiness summaries without fabricated grade predictions',
                  'Full user control to delete uploaded assignments and reports permanently',
                ].map((point) => (
                  <div key={point} className="flex items-start gap-2.5">
                    <CheckCircle2 className="h-4 w-4 text-emerald-600 dark:text-emerald-400 mt-0.5 shrink-0" />
                    <span>{point}</span>
                  </div>
                ))}
              </CardContent>
            </Card>
          </div>
        </section>
      </main>

      <footer className="border-t border-border bg-surface py-8">
        <div className="max-w-6xl mx-auto px-5 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 text-sm text-muted-foreground">
          <div>
            <p className="font-medium text-foreground">SubmitCheck</p>
            <p className="text-xs">
              Open-source academic submission assistant (MIT License) · Runs on Windows, macOS, and
              Linux.
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-4">
            <a
              href="https://github.com/sumpanha/SubmitCheckOSS"
              target="_blank"
              rel="noreferrer"
              className="inline-flex items-center gap-1.5 hover:text-foreground transition-colors"
            >
              <Github className="h-4 w-4" />
              GitHub Repository
            </a>
            <a
              href="https://github.com/sumpanha/SubmitCheckOSS/archive/refs/heads/main.zip"
              target="_blank"
              rel="noreferrer"
              className="inline-flex items-center gap-1.5 text-foreground font-medium hover:underline"
            >
              <Download className="h-4 w-4" />
              Download MIT Source Code (.zip)
            </a>
          </div>
        </div>
      </footer>
    </div>
  );
}
