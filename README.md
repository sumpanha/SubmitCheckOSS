# SubmitCheck

**Check smarter. Submit confidently.**

SubmitCheck is an open-source academic submission assistant built for university students, project groups, lecturers, and researchers. Upload your lecturer's assignment requirements (**File A**) alongside your completed draft (**File B**) to extract structured requirements, review and confirm them, inspect evidence-grounded gaps in a split-view workspace, and download an explainable readiness report before submitting.

> **Academic Integrity Notice:** SubmitCheck is a preparation and review assistant. It never guarantees grades, plagiarism-free status, or AI-authorship certainty.

## Status & Roadmap

- **Phase 1 (Implemented — Working MVP):**
  - JWT Authentication & per-user authorization
  - Student Dashboard & Assignment workspaces
  - Secure multi-format File Checker upload & parsing (**PDF, DOCX, PPTX, TXT, MP4** metadata)
  - Deterministic Requirement Extraction from File A + interactive Student Review & Confirm workflow
  - Evidence-grounded Requirement Comparison Engine (`Met`, `Partially met`, `Not met`, `Needs manual review`, `Unable to determine`)
  - Split-view Document Comparison workspace & downloadable Markdown / JSON explainable reports
  - Light & Dark themes, Profile & Privacy Settings (AI consent defaults to OFF)
- **Phase 2 (Planned):** Group workspaces, Kanban task board, intelligent task distribution, Presentation Role Generator (auto-assign, speaking-time balancing, rehearsal timer, shareable plans)
- **Phase 3 (Planned):** Citation & Reference Checker (APA 7, MLA 9, IEEE, Harvard + DOI checks), Authorized Similarity Checker, Document Revision History, Opt-in Experimental AI-Writing Signals
- **Phase 4 (Planned):** Production hardening, ClamAV scanning, Redis async workers, WCAG AA audit, OpenTelemetry observability

See [docs/roadmap.md](docs/roadmap.md), [docs/architecture.md](docs/architecture.md), [docs/database-schema.md](docs/database-schema.md), [docs/api-contracts.md](docs/api-contracts.md), and [docs/frontend-structure.md](docs/frontend-structure.md).

## Tech Stack

- **Frontend:** React, TypeScript, Vite, Tailwind CSS, shadcn/ui primitives, Framer Motion, TanStack Query, React Hook Form + Zod, Lucide Icons
- **Backend:** Java 21, Spring Boot 3.5, Spring Security (JWT), Spring Data JPA, Spring Validation, Flyway, Apache PDFBox, Apache POI, Springdoc OpenAPI, Maven
- **Infrastructure:** PostgreSQL 16, Redis 7, MinIO (S3-compatible object storage), Docker Compose, GitHub Actions

## Local Development Setup

### Prerequisites

- **Java 21** (Temurin / OpenJDK 21)
- **Maven 3.9+**
- **Node.js 20+** and **npm 10+**
- **Docker** and **Docker Compose** (for PostgreSQL, Redis, and MinIO)

### 1. Clone & Configure Environment

**Linux / macOS:**
```bash
git clone https://github.com/sumpanha/SubmitCheckOSS.git
cd SubmitCheckOSS
cp .env.example .env
```

**Windows (PowerShell):**
```powershell
git clone https://github.com/sumpanha/SubmitCheckOSS.git
cd SubmitCheckOSS
Copy-Item .env.example .env
```

### 2. Start Infrastructure Services

```bash
docker compose up -d postgres redis minio minio-init
```

### 3. Run the Backend (Spring Boot)

**Linux / macOS:**
```bash
cd backend
mvn spring-boot:run
```

**Windows (PowerShell):**
```powershell
cd backend
mvn spring-boot:run
```

The API starts at `http://localhost:8080` and interactive Swagger UI is available at `http://localhost:8080/swagger-ui.html`.

### 4. Run the Frontend (React + Vite)

In a second terminal:
```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`.

## Running Tests

### Backend Tests
```bash
cd backend
mvn test
```

### Frontend Tests & Production Build
```bash
cd frontend
npm test
npm run build
```

## Contributing & Security

- Read [CONTRIBUTING.md](CONTRIBUTING.md) and [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) before opening a PR.
- Report security vulnerabilities privately via [SECURITY.md](SECURITY.md).

## License

Released under the [MIT License](LICENSE).
