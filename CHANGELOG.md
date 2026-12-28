# Changelog

All notable changes to SubmitCheck are documented in this file.

## [Unreleased]

### Added
- Complete system architecture, PostgreSQL/Flyway database schema, REST API contracts, frontend UX blueprint, and phased roadmap.
- Open-source documentation (`README.md`, MIT `LICENSE`, `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, `SECURITY.md`, GitHub templates, Docker Compose, CI) with Windows, macOS, and Linux setup instructions.
- Phase 1 Working MVP: authentication, assignment workspaces, secure multi-format document parsing (PDF/DOCX/PPTX/TXT/MP4), requirement extraction & student review, evidence-grounded comparison engine, split-view results UI, and downloadable Markdown/JSON reports.
- Phase 2 Collaboration & Presentations: Flyway `V2` migration, Group Workspaces, member invitations, Kanban Task Board & My Tasks with Rehearsal Timer, fair requirement-driven task distribution proposals with team approval, document-grounded Presentation Role Generator (auto-assign, speaker transitions, practice checklist, manual reassignment), and Share Plan export (`.md` / `.json`).
- Phase 3 Academic Quality Tools: Flyway `V3` migration, Citation & Reference Checker (APA 7 / MLA 9 / IEEE / Harvard), Authorized Local-Corpus Similarity Checker, Document Revision History + Version Diffing + Notes, and honest opt-in Experimental AI Signals (`DISABLED` / `UNAVAILABLE`).
- Phase 4 Production Hardening: security headers filter, rate limiting (`429`), request correlation structured logging, ClamAV malware scanner adapter, multi-stage Docker builds, route-level frontend code splitting, deployment guide, and WCAG AA / security review documentation.
