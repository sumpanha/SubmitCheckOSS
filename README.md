# SubmitCheck

**Check smarter. Submit confidently.**

SubmitCheck is an open-source academic submission assistant built for university students, project groups, lecturers, and researchers. Upload your lecturer's assignment requirements (**File A**) alongside your completed draft (**File B**) to extract structured requirements, review and confirm them, inspect evidence-grounded gaps in a split-view workspace, manage group tasks, auto-assign presentation speaking roles, and export shareable plans before submitting.

> **Academic Integrity Notice:** SubmitCheck is a preparation and review assistant. It never guarantees grades, plagiarism-free status, or AI-authorship certainty.

## Implemented Features & Roadmap

- **Phase 1 — Assignment Requirement Checker (Implemented):**
  - JWT Authentication & per-user authorization
  - Student Dashboard & Assignment workspaces
  - **File Checker:** Secure multi-format upload & validation (**PDF, DOCX, PPTX, TXT, MP4** metadata) comparing File A (university assignment brief) vs File B (student submission)
  - Deterministic Requirement Extraction from File A + interactive Student Review & Confirm workflow
  - Evidence-grounded Requirement Comparison Engine (`Met`, `Partially met`, `Not met`, `Needs manual review`, `Unable to determine`)
  - Split-view Document Comparison workspace & downloadable Markdown / JSON explainable reports
  - Light & Dark themes, Profile & Privacy Settings (AI consent defaults to OFF)
- **Phase 2 — Collaboration & Presentations (Implemented):**
  - **Group Workspaces:** Create project groups, invite/add members with focus areas and weekly availability, role-based access
  - **Group Tasks & Intelligent Distribution:** Kanban board (`To Do` / `In Progress` / `Review` / `Done`), fair task distribution proposals requiring member approval, task comments, and activity history
  - **My Tasks & Rehearsal Timer:** Personal responsibility list across groups paired with an interactive countdown/overtime rehearsal timer
  - **Auto-Assign Presentation Planner:** Splits uploaded submission sections across team members with balanced speaking time, document-grounded speaking notes, suggested speaker transitions, practice checklist, and manual reassignment
  - **Share Plan:** Export individual or full-group responsibility plans and speaker cue sheets (`.md` / `.json`)
- **Phase 3 (Planned):** Citation & Reference Checker (APA 7, MLA 9, IEEE, Harvard + DOI verification), Authorized Similarity Checker, Document Revision History, Opt-in Experimental AI-Writing Signals
- **Phase 4 (Planned):** Production hardening, ClamAV malware scanning, Redis async workers, WCAG AA audit, OpenTelemetry observability

See [docs/architecture.md](docs/architecture.md), [docs/database-schema.md](docs/database-schema.md), [docs/api-contracts.md](docs/api-contracts.md), [docs/frontend-structure.md](docs/frontend-structure.md), and [docs/roadmap.md](docs/roadmap.md).

## Cross-Platform Download & Setup (Windows, macOS, and Linux)

SubmitCheck is written in cross-platform Java 21 (Spring Boot) and TypeScript (React + Vite) with no OS-specific scripts required.

### Option A — Download Source Code Archive (No Git Required)

Download the MIT-licensed `.zip` archive directly:
- https://github.com/sumpanha/SubmitCheckOSS/archive/refs/heads/main.zip

Extract the archive on **Windows**, **macOS**, or **Linux**, then open a terminal inside the extracted folder.

### Option B — Clone with Git

```bash
git clone https://github.com/sumpanha/SubmitCheckOSS.git
cd SubmitCheckOSS
```

### Prerequisites

| Tool | Version | Windows | macOS | Linux |
|---|---|---|---|---|
| Java JDK | **21 (LTS)** | `winget install EclipseAdoptium.Temurin.21.JDK` | `brew install --cask temurin@21` | `sudo apt install temurin-21-jdk` / `dnf install java-21-openjdk` |
| Apache Maven | **3.9+** | `winget install Apache.Maven` | `brew install maven` | `sudo apt install maven` / `dnf install maven` |
| Node.js & npm | **20+ / 10+** | `winget install OpenJS.NodeJS.LTS` | `brew install node@20` | `nvm install 20` |
| Docker Desktop *(optional)* | Latest | Docker Desktop for Windows | Docker Desktop for Mac | Docker Engine + Compose plugin |

### Quickstart Without Docker (Local Embedded H2 Database)

Works identically on **Windows (PowerShell / CMD)**, **macOS (Terminal)**, and **Linux**:

**Terminal 1 — Backend (http://localhost:8080, Swagger UI at http://localhost:8080/swagger-ui.html):**
```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

**Terminal 2 — Frontend (http://localhost:5173):**
```bash
cd frontend
npm install
npm run dev
```

### Full Infrastructure Mode (PostgreSQL 16 + Redis 7 + MinIO S3)

**Windows (PowerShell):**
```powershell
Copy-Item .env.example .env
docker compose up -d postgres redis minio minio-init
cd backend
mvn spring-boot:run
```

**macOS / Linux:**
```bash
cp .env.example .env
docker compose up -d postgres redis minio minio-init
cd backend
mvn spring-boot:run
```

Then start the frontend in a second terminal:
```bash
cd frontend
npm install
npm run dev
```

## Running Tests

**Backend (Windows / macOS / Linux):**
```bash
cd backend
mvn test
```

**Frontend (Windows / macOS / Linux):**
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
