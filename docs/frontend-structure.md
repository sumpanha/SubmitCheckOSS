# SubmitCheck Frontend Page Structure & UX Design

## 1. Visual Direction

- **Aesthetic:** Clean, academic-editorial SaaS — crisp typography (`Inter` / system sans + `JetBrains Mono` for metrics/code), neutral warm-slate surfaces, restrained deep-indigo primary accent, semantic status tokens (emerald for `Met`, amber for `Partially met`, rose for `Not met`, sky for `Needs manual review`, slate for `Unable to determine`).
- **Themes:** Light and Dark mode persisted in `localStorage` with WCAG AA contrast compliance.
- **Motion:** Subtle Framer Motion transitions for page entry, panel switches, and status filters (respecting `prefers-reduced-motion`).
- **Integrity:** No fabricated metrics, no fake "98% A+ Grade Predicted" gauges, no misleading plagiarism claims.

## 2. Route Map (14 Required Pages)

| # | Page | Route | Phase | Key Capabilities |
|---|---|---|---|---|
| 1 | Landing Page | `/` | 1 | Value proposition, 3-step File A vs File B walkthrough, feature overview, MIT-licensed source code download/repo link in footer |
| 2 | Sign Up / Login | `/login`, `/register` | 1 | Zod-validated auth forms, clear server error feedback |
| 3 | Student Dashboard | `/dashboard` | 1 | Welcome header, recent assignments, active groups, upcoming deadlines, my tasks, recent analysis reports, quick upload CTA |
| 4 | New Assignment | `/assignments/new` | 1 | Create assignment metadata (title, course code, due date, description) |
| 5 | Document Upload | `/assignments/:id/upload` | 1 | Dual upload cards: File A (Lecturer Requirements) & File B (Student Submission), supports PDF/DOCX/PPTX/TXT/MP4 with format validation and parsed stats |
| 6 | Requirement Review | `/assignments/:id/requirements` | 1 | Review extracted requirements, edit/add/remove items, adjust expected word count / citation style / mandatory flags, confirm list |
| 7 | Assignment Analysis | `/assignments/:id/analysis` | 1 | Launch/re-run comparison engine, view processing state and run history |
| 8 | Detailed Results (Split View) | `/assignments/:id/results/:analysisId` | 1 | **Left panel:** Filterable lecturer requirements (`Met`, `Partially met`, `Not met`, `Needs manual review`, `Unable to determine`). **Right panel:** Parsed student document with highlighted evidence section/paragraph and actionable recommendations + readiness banner + report download |
| 9 | Group Workspace | `/groups` | 2 | Create groups, invite members, roles, shareable plan export |
| 10 | Task Board | `/tasks` | 2 | Kanban board (To Do / In Progress / Review / Done), My Tasks view, intelligent task distribution |
| 11 | Presentation Planner | `/presentations` | 2 | Auto-assign presentation sections & speaking time, document-grounded notes, rehearsal timer, share plan |
| 12 | Document History | `/assignments/:id/history` | 3 | Version uploads, timestamps, change summaries, activity timeline |
| 13 | Reports | `/reports` | 1 | Centralized library of all analysis reports with Markdown/JSON export |
| 14 | Profile and Settings | `/settings` | 1 | Account details, theme preference, AI provider consent toggle (default OFF), experimental AI-writing detection opt-in (default OFF), document deletion guidance |

## 3. Split-View Document Comparison UX

```text
+-----------------------------------------------------------------------------------+
| Readiness Summary: 8 Met · 2 Partially Met · 1 Not Met · 3 Needs Manual Review    |
| [Filter: All | Not met | Partially met | Met | Manual review]  [Download Report]  |
+---------------------------------------+-------------------------------------------+
| LEFT PANEL: Lecturer Requirements     | RIGHT PANEL: Student Document + Evidence  |
|                                       |                                           |
| [NOT MET] Minimum Word Count          | Selected Finding Detail Card:             |
|   Expected: 1500 - 2500 words         |   What was checked: Body word count       |
|                                       |   Evidence: Found 1,120 words             |
| [MET] Methodology Section      <--SEL |   Recommendation: Expand methodology...   |
|   Found on Page 3 · 420 words         | ----------------------------------------- |
|                                       | Document Outline & Highlighted Section:   |
| [MANUAL] Critical Evaluation          |   > 1. Introduction (Page 1)              |
|   Rubric criterion                    |   > 2. Methodology (Page 3) [HIGHLIGHTED] |
|                                       |     "We designed a modular..."            |
+---------------------------------------+-------------------------------------------+
```
