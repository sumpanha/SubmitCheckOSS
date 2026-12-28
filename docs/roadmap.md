# SubmitCheck Implementation Roadmap, Risks & Acceptance Criteria

## 1. Open-Source License Recommendation

| License | Strengths | Tradeoffs | Fit for SubmitCheck |
|---|---|---|---|
| **MIT (Recommended)** | Ultra-permissive, maximally familiar to students/universities/contributors, zero friction for adoption or classroom forks, aligns with the MIT-licensed footer link requirement | Does not include explicit patent grant or copyleft share-alike | **Best fit** for wide student & contributor adoption |
| Apache-2.0 | Explicit patent grant and contributor license clarity | Slightly more verbose NOTICE/attribution obligations | Strong enterprise alternative |
| AGPL-3.0 | Requires hosted SaaS forks to open-source modifications | Friction for universities or EdTech teams integrating internally | Better only if preventing closed-source SaaS forks is top priority |

**Decision:** Adopt the **MIT License** (`LICENSE`), matching the project goal of frictionless student and academic open-source adoption.

---

## 2. Phased Implementation Roadmap

### Phase 1 — Working MVP (Current Focus)
1. Architecture, DB schema, API contracts, OSS community docs, Docker Compose, CI pipeline.
2. Spring Boot 3.5 modular monolith scaffold, Flyway `V1` schema, JWT authentication, centralized exception handling, OpenAPI docs.
3. Assignment CRUD + secure multi-format upload & parsing (PDF, DOCX, PPTX, TXT, MP4 metadata).
4. Deterministic requirement extraction from File A + student review/edit/confirm workflow.
5. Requirement-to-submission comparison engine (5-status taxonomy, evidence spans, readiness summary) + downloadable Markdown/JSON reports.
6. React + TypeScript + Vite + Tailwind + shadcn/ui SPA: Landing, Auth, Dashboard, New Assignment, Upload, Requirement Review, Split-View Analysis Results, Reports, Settings.
7. End-to-end backend unit/integration tests + frontend build/component tests.

### Phase 2 — Collaboration & Presentations
1. Group workspaces, invitations, role-based access (`OWNER`, `MEMBER`, `REVIEWER`).
2. Kanban Task Board (To Do / In Progress / Review / Done), My Tasks view, deadlines, comments, attachments.
3. Intelligent task distribution engine grounded in confirmed assignment requirements.
4. Presentation Role Generator: auto-assign sections & speaking time, document-grounded speaking notes, rehearsal timer, share/export individual & group plans.

### Phase 3 — Academic Quality Tools
1. Citation & Reference Checker (APA 7, MLA 9, IEEE, Harvard + Crossref DOI metadata verification).
2. Authorized Similarity Checker (uploaded docs + local authorized collection, n-gram/shingle passage highlights).
3. Authorship & Revision History (version snapshots, diffs, progress timeline clearly separated from verified authorship).
4. Optional, opt-in Experimental AI-Writing Signals (displays `Unavailable` unless a validated model is explicitly configured).

### Phase 4 — Production Hardening
1. Async worker queues via Redis + idempotent job execution.
2. ClamAV malware scanning integration, rate limiting, security audit.
3. WCAG 2.1 AA accessibility audit, performance tuning, OpenTelemetry observability.
4. Production deployment guides & contributor onboarding walkthroughs.

---

## 3. Technical Risks & Mitigations

| Risk | Impact | Mitigation |
|---|---|---|
| Scanned image-only PDFs contain no selectable text | Parser extracts 0 words, risking false `NOT_MET` | Detect low text density per page; mark text-dependent checks `UNABLE_TO_DETERMINE` with clear guidance instead of false `NOT_MET` |
| Noisy or unstructured lecturer PDFs miss rules | Incomplete requirement list | Mandatory Student Review & Edit step before analysis; allow manual add/edit/delete |
| Keyword-only matching creates false confidence | Student submits weak work thinking it is `MET` | Require heading + substantive word depth for sections; classify subjective rubric items as `NEEDS_MANUAL_REVIEW` |
| Malicious uploads (XXE in DOCX/PPTX, zip bombs, oversized files) | Server DoS or data leak | Strict extension + magic-byte validation, max file size limits, hardened POI XML configuration, opaque UUID storage keys |
| Unconsented external AI data transfer | Academic privacy violation | Default `aiConsentEnabled=false`; deterministic core engine requires zero external API calls |

---

## 4. Measurable Acceptance Criteria (Phase 1 MVP)

1. **Auth & Security:** Users can register, log in, and only access their own assignments/documents (`403`/`404` on unauthorized access), verified by automated integration tests.
2. **File Validation & Parsing:** Uploading valid PDF, DOCX, PPTX, TXT, and MP4 files succeeds and extracts structured metadata/sections; invalid extensions, spoofed magic bytes, or oversized files return structured `400` errors.
3. **Requirement Extraction & Review:** Uploading an assignment brief extracts sections, word-count limits, citation style, reference count, figures/tables, and rubric items; students can edit, add, delete, and confirm them before analysis.
4. **Evidence-Grounded Comparison:** Running analysis compares confirmed requirements against File B and produces findings in the 5-state taxonomy with exact evidence (word counts, page/heading references, excerpts) — never returning `MET` for empty headings.
5. **Downloadable Report:** Students can export an explainable Markdown or JSON report containing the readiness summary, non-guarantee disclaimer, and every finding's evidence and recommendation.
6. **End-to-End UI:** All Phase 1 routes render cleanly in light and dark mode with split-view requirement-to-document highlighting, working filters, and zero hardcoded fake analysis results.
7. **Automated Verification:** `mvn test` and `npm run build` + `npm test` pass cleanly from a fresh checkout.
