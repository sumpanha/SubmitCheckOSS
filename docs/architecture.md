# SubmitCheck Architecture

**Tagline:** Check smarter. Submit confidently.

## 1. Architectural Style

SubmitCheck starts as a **modular monolith** in Java 21 + Spring Boot 3.5 with a React + TypeScript SPA frontend. Domain modules communicate through explicit Java interfaces and DTOs, avoiding cross-domain repository access so high-load or specialized workloads (document parsing, similarity indexing, optional LLM adapters) can later be extracted into standalone workers or microservices without rewriting domain logic.

```mermaid
flowchart TB
    UI["React + TypeScript SPA<br/>(Vite, Tailwind, shadcn/ui, TanStack Query)"]
    API["Spring Boot 3.5 Modular Monolith<br/>(/api/v1 REST + OpenAPI)"]

    subgraph CoreDomains["Core Domain Modules"]
        Auth["auth & users"]
        Assign["assignments & documents"]
        Extract["requirements (Extraction + Review)"]
        Analyze["analysis (Comparison Engine)"]
        Reports["reports (Explainable Exports)"]
        Collab["groups, tasks, presentations (Phase 2)"]
        Quality["citations, similarity, history, ai-signals (Phase 3)"]
    end

    subgraph Infra["Infrastructure"]
        PG["PostgreSQL 16 (Flyway Migrations)"]
        Redis["Redis 7 (Cache & Async Job Coordination)"]
        S3["S3-Compatible Object Storage (MinIO / AWS S3 / Local Dev)"]
        AI["Optional LLM Provider (Opt-in, Explicit User Consent)"]
    end

    UI -->|HTTPS JSON / Multipart| API
    API --> Auth
    API --> Assign
    API --> Extract
    API --> Analyze
    API --> Reports
    API --> Collab
    API --> Quality

    CoreDomains --> PG
    CoreDomains --> Redis
    Assign --> S3
    Extract -.->|Opt-in only| AI
    Analyze -.->|Opt-in only| AI
```

## 2. Core Design Principles

1. **Provider-Independent Core Engine:** Requirement extraction and submission comparison run deterministically using Apache PDFBox, Apache POI, structural heuristics, and rule evaluators. External LLMs (via Spring AI or HTTP adapters) are strictly optional enhancers gated behind explicit per-user consent.
2. **Human-in-the-Loop Verification:** Extracted requirements are always surfaced to the student for review, editing, and confirmation before comparison runs.
3. **Evidence-Grounded, Non-Deceptive Output:** Every finding links back to a specific requirement item and, whenever available, exact page number, heading, and paragraph index in the student submission. Findings use a five-state epistemic taxonomy:
   - `MET` — Objective or strongly evidenced structural/content compliance.
   - `PARTIALLY_MET` — Present but incomplete (e.g., heading exists with minimal content, or partial coverage of sub-criteria).
   - `NOT_MET` — Clearly absent or violates an explicit quantitative constraint (e.g., outside word-count bounds, missing required section).
   - `NEEDS_MANUAL_REVIEW` — Subjective rubric criteria, nuanced argument quality, or ambiguous evidence requiring student/lecturer judgment.
   - `UNABLE_TO_DETERMINE` — Unparseable element (e.g., scanned image-only PDF without OCR, binary media content, or unverifiable external condition).
4. **No False Guarantees:** SubmitCheck never guarantees grades, plagiarism-free status, or AI-authorship certainty.

## 3. Backend Domain Boundaries

| Module | Package | Responsibility | Phase |
|---|---|---|---|
| `common` | `com.submitcheck.common` | Shared exceptions, RFC-7807 error responses, pagination, file safety validators | 1 |
| `config` | `com.submitcheck.config` | Security, CORS, OpenAPI, storage, async executor | 1 |
| `auth` | `com.submitcheck.auth` | Registration, login, JWT access tokens, password hashing (BCrypt) | 1 |
| `users` | `com.submitcheck.users` | User profiles, roles (`STUDENT`, `LECTURER`, `ADMIN`), privacy/AI consent preferences | 1 |
| `assignments` | `com.submitcheck.assignments` | Assignment workspaces, metadata, deadlines, ownership & authorization | 1 |
| `documents` | `com.submitcheck.documents` | Secure uploads (`REQUIREMENT`, `SUBMISSION`), magic-byte validation, storage abstraction, multi-format parsing (PDF, DOCX, PPTX, TXT, MP4 metadata) | 1 |
| `requirements` | `com.submitcheck.requirements` | Deterministic requirement extraction from File A, CRUD review/editing, confirmation workflow | 1 |
| `analysis` | `com.submitcheck.analysis` | Requirement-to-submission comparison engine, readiness calculation, explainable findings | 1 |
| `reports` | `com.submitcheck.reports` | Downloadable explainable reports (Markdown, JSON, future PDF) | 1 |
| `groups` | `com.submitcheck.groups` | Collaborative group workspaces, invites, roles | 2 |
| `tasks` | `com.submitcheck.tasks` | Kanban board, fair task distribution suggestions, deadlines, comments | 2 |
| `presentations` | `com.submitcheck.presentations` | Presentation role allocation, speaking-time balancing, document-grounded notes, rehearsal timer | 2 |
| `citations` | `com.submitcheck.citations` | APA 7 / MLA 9 / IEEE / Harvard checks, in-text/bibliography cross-matching, Crossref DOI lookup | 3 |
| `similarity` | `com.submitcheck.similarity` | Authorized local-corpus & uploaded-document n-gram / shingle similarity with highlighted passages | 3 |
| `history` | `com.submitcheck.history` | Version snapshots, diffs, change summaries, activity timeline (distinct from verified authorship) | 3 |
| `notifications` | `com.submitcheck.notifications` | Deadline reminders, analysis completion, group task updates | 2–3 |

## 4. Document Parsing & Comparison Pipeline

```mermaid
flowchart LR
    FileA["File A: Assignment Requirements<br/>(PDF / DOCX / TXT)"] --> ParseA["Safe Document Parser"]
    ParseA --> Extract["Deterministic Requirement Extractor"]
    Extract --> Review["Student Review & Edit<br/>(Confirm Requirements)"]

    FileB["File B: Student Submission<br/>(PDF / DOCX / PPTX / TXT / MP4)"] --> ParseB["Safe Document Parser"]
    ParseB --> Sections["Structured Sections,<br/>Pages, Paragraphs,<br/>Word Counts, Citations,<br/>Figures/Tables"]

    Review --> Engine["Requirement Comparison Engine"]
    Sections --> Engine
    Engine --> Findings["Explainable Findings +<br/>Evidence Spans +<br/>Readiness Summary"]
    Findings --> Export["Downloadable Report<br/>(Markdown / JSON)"]
```

### Avoiding Naive Keyword Matching

The comparison engine evaluates each requirement by category:
- **Required Sections:** Matches normalized section headings AND verifies substantive depth (minimum paragraph/word threshold, non-placeholder text). A heading with fewer than 25 words is flagged `PARTIALLY_MET`, never `MET`.
- **Word Count Limits:** Computes actual body word count (excluding blank/header noise where detectable) against exact min/max bounds with clear numerical evidence.
- **Citation Style & Minimum References:** Inspects dedicated References/Bibliography sections and counts distinct entries + in-text citation markers; flags inconsistencies rather than claiming full bibliographic verification until Phase 3 DOI/style parsing runs.
- **Diagrams / Tables / Figures:** Scans DOCX tables/drawings, PPTX slide objects, and figure/table captions across pages.
- **Rubric Criteria & Learning Objectives:** Performs multi-term topical overlap across paragraphs, extracts the strongest candidate evidence spans with page/heading references, and defaults subjective quality criteria to `NEEDS_MANUAL_REVIEW` (or `PARTIALLY_MET` / `NOT_MET` if completely unaddressed) rather than falsely asserting `MET`.
- **File & Media Validation (PDF, DOCX, PPTX, TXT, MP4):** Verifies magic bytes, container integrity, page/slide count, non-empty extractable text, or MP4 box/container structure.

## 5. Security & Privacy Controls

- **Authentication & Authorization:** Stateless JWT Bearer authentication with BCrypt password hashing; every assignment, document, requirement, and analysis endpoint verifies ownership (`ownerId == currentUser.id`) or group membership (Phase 2).
- **Safe File Handling:** Strict allowlist of extensions + MIME types + file header magic bytes, configurable max file size (`25 MB` default for documents, `100 MB` for MP4), randomized UUID storage keys (never trusting user filenames on disk), XXE-hardened Apache POI parsing, and pluggable malware scanner interface (`MalwareScanner` — no-op/ClamAV adapter).
- **Private Storage:** Documents are stored outside web roots in private S3 buckets or local private storage directories; downloads are mediated through authorized backend endpoints.
- **AI Privacy Gate:** `aiConsentEnabled` defaults to `false` on user accounts. No document text leaves the server unless explicitly enabled by the user and an AI provider is configured.
- **Retention & Deletion:** Users can permanently delete documents and assignments, removing both database metadata and stored binary objects.
