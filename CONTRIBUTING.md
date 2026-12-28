# Contributing to SubmitCheck

Thank you for contributing to **SubmitCheck**!

## Development Workflow

1. Fork the repository and create a topic branch from `main` (e.g., `feat/citation-apa7-parser`, `fix/docx-table-count`).
2. Keep pull requests focused and atomic. Avoid combining unrelated refactors with feature work.
3. Follow our ethical and accuracy principles:
   - Never fabricate analysis scores, grade predictions, or plagiarism guarantees.
   - Always cite evidence (page, heading, paragraph, or concrete count) in comparison findings.
   - Keep the core checking engine functional without requiring proprietary AI keys.
4. Add unit and/or integration tests for every backend or frontend change.
5. Run the test suites locally before opening a pull request:
   - Backend: `cd backend && mvn test`
   - Frontend: `cd frontend && npm test && npm run build`

## Commit Convention

Use Conventional Commits:
- `feat(backend): ...`
- `feat(frontend): ...`
- `fix(...): ...`
- `docs: ...`
- `test(...): ...`
- `chore: ...`

## Code of Conduct

All contributors are expected to uphold our [Code of Conduct](CODE_OF_CONDUCT.md).
