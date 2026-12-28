<p align="center">
  <img src="assets/logo.svg" alt="SubmitCheck — Check smarter. Submit confidently." width="460" />
</p>

<p align="center">
  <strong>Open-source academic submission assistant for Windows, macOS, and Linux.</strong><br/>
  Compare lecturer assignment briefs (File A) against student drafts (File B), coordinate group tasks, and plan presentations.
</p>

---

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
- **Phase 3 — Academic Quality Tools (Implemented):**
  - **Citation & Reference Checker:** APA 7, MLA 9, IEEE, and Harvard (with configurable institutional variants); detects unmatched in-text citations, uncited references, duplicates, style mixing, incomplete metadata, and DOI format issues with non-destructive suggested fixes
  - **Authorized Similarity Checker:** Compares submissions only against user-uploaded workspace documents and a user-authorized local collection, highlighting exact and near-duplicate passages with clear scope and "similarity is not plagiarism" explanations
  - **Document Revision History & Diff:** Chronological version timeline, word deltas, revision notes, and section/line version diffs (clearly distinguished from verified authorship)
  - **Experimental AI-Writing Signals:** Strictly opt-in; displays `Unavailable` rather than artificial scores when no validated model is configured
- **Phase 4 — Production Hardening (Implemented):**
  - Security headers (`nosniff`, `DENY`, `no-store`, `Referrer-Policy`, `Permissions-Policy`), per-IP rate limiting (`429`), request correlation IDs (`X-Request-Id`) with structured latency logging, ClamAV `INSTREAM` scanner adapter, route-level frontend code splitting, multi-stage non-root Dockerfiles, and deployment + accessibility/security guides ([docs/deployment.md](docs/deployment.md), [docs/accessibility-security-review.md](docs/accessibility-security-review.md))

See [docs/architecture.md](docs/architecture.md), [docs/database-schema.md](docs/database-schema.md), [docs/api-contracts.md](docs/api-contracts.md), [docs/frontend-structure.md](docs/frontend-structure.md), and [docs/roadmap.md](docs/roadmap.md).

## Quick Download & Install (Windows, macOS, and Linux)

### 1-Line Terminal Installer (Recommended)

**Linux & macOS (Bash / Zsh):**
```bash
curl -fsSL https://raw.githubusercontent.com/sumpanha/SubmitCheckOSS/main/scripts/install.sh | bash
submitcheck start
```

**Windows (PowerShell):**
```powershell
irm https://raw.githubusercontent.com/sumpanha/SubmitCheckOSS/main/scripts/install.ps1 | iex
submitcheck start
```

### Linux Native Packages (`dnf` / `apt` via GitHub Releases)

When a version tag (e.g., `v0.1.0`) is published on [GitHub Releases](https://github.com/sumpanha/SubmitCheckOSS/releases), you can install SubmitCheck natively with your system package manager:

**Fedora / RHEL (`dnf`):**
```bash
curl -LO https://github.com/sumpanha/SubmitCheckOSS/releases/latest/download/submitcheck-0.1.0-1.noarch.rpm
sudo dnf install ./submitcheck-0.1.0-1.noarch.rpm
submitcheck
```

**Ubuntu / Debian (`apt`):**
```bash
curl -LO https://github.com/sumpanha/SubmitCheckOSS/releases/latest/download/submitcheck_0.1.0_all.deb
sudo apt install ./submitcheck_0.1.0_all.deb
submitcheck
```

### Docker 1-Command Run (Windows, macOS, Linux — No Java/Node Required)

```bash
git clone https://github.com/sumpanha/SubmitCheckOSS.git && cd SubmitCheckOSS && docker compose --profile full up --build
```
Then open **http://localhost:8081**.

### Direct Source Code Download (No Git Required)

Download the MIT-licensed `.zip` archive directly:
- https://github.com/sumpanha/SubmitCheckOSS/archive/refs/heads/main.zip

Extract the archive on **Windows**, **macOS**, or **Linux**, then open a terminal inside the extracted folder.

### Manual Development Setup (Clone with Git)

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
