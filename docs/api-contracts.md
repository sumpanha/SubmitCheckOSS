# SubmitCheck REST API Contracts (`/api/v1`)

All endpoints return JSON unless otherwise noted (`multipart/form-data` for uploads, `text/markdown` for Markdown report downloads). All protected endpoints require `Authorization: Bearer <jwt>`.

## Error Envelope

Errors follow a consistent structured format:

```json
{
  "timestamp": "2026-12-28T04:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "code": "VALIDATION_ERROR",
  "message": "One or more fields are invalid.",
  "path": "/api/v1/assignments",
  "fieldErrors": {
    "title": "must not be blank"
  }
}
```

---

## 1. Authentication & Users

| Method | Path | Auth | Description |
|---|---|---|---|
| `POST` | `/api/v1/auth/register` | Public | Register a new student or lecturer account |
| `POST` | `/api/v1/auth/login` | Public | Authenticate and return JWT + user profile |
| `GET` | `/api/v1/users/me` | Bearer | Get current user profile and privacy settings |
| `PATCH` | `/api/v1/users/me` | Bearer | Update display name, institution, AI consent flags |

### `POST /api/v1/auth/register`
```json
// Request
{
  "fullName": "Alex Chen",
  "email": "alex.chen@university.edu",
  "password": "StrongPassword123!",
  "institution": "State University"
}
// Response 201 Created
{
  "accessToken": "<jwt>",
  "tokenType": "Bearer",
  "expiresInSeconds": 86400,
  "user": {
    "id": "uuid",
    "email": "alex.chen@university.edu",
    "fullName": "Alex Chen",
    "role": "STUDENT",
    "institution": "State University",
    "aiConsentEnabled": false,
    "aiDetectionEnabled": false
  }
}
```

---

## 2. Assignments

| Method | Path | Auth | Description |
|---|---|---|---|
| `GET` | `/api/v1/assignments` | Bearer | List assignments owned by current user (ordered by `updatedAt DESC`) |
| `POST` | `/api/v1/assignments` | Bearer | Create a new assignment workspace |
| `GET` | `/api/v1/assignments/{assignmentId}` | Bearer | Get assignment details, uploaded documents, requirement counts, latest analysis summary |
| `PATCH` | `/api/v1/assignments/{assignmentId}` | Bearer | Update title, course code, description, due date |
| `DELETE` | `/api/v1/assignments/{assignmentId}` | Bearer | Delete assignment, findings, and stored files |

---

## 3. Documents (File Checker: File A Requirements vs File B Submission)

| Method | Path | Auth | Description |
|---|---|---|---|
| `POST` | `/api/v1/assignments/{assignmentId}/documents` | Bearer | Multipart upload (`file`, `role=REQUIREMENT|SUBMISSION`). Supports PDF, DOCX, PPTX, TXT, MP4. Validates magic bytes, size, and parses structure immediately. |
| `GET` | `/api/v1/assignments/{assignmentId}/documents` | Bearer | List uploaded documents for the assignment |
| `GET` | `/api/v1/assignments/{assignmentId}/documents/{documentId}` | Bearer | Get document metadata + parsed sections for split-view rendering |
| `DELETE` | `/api/v1/assignments/{assignmentId}/documents/{documentId}` | Bearer | Delete stored binary and metadata |

---

## 4. Requirements Extraction & Review

| Method | Path | Auth | Description |
|---|---|---|---|
| `POST` | `/api/v1/assignments/{assignmentId}/requirements/extract` | Bearer | Parse File A (`REQUIREMENT` document) and populate structured requirements for review |
| `GET` | `/api/v1/assignments/{assignmentId}/requirements` | Bearer | List all requirements for the assignment |
| `POST` | `/api/v1/assignments/{assignmentId}/requirements` | Bearer | Manually add a requirement |
| `PATCH` | `/api/v1/assignments/{assignmentId}/requirements/{requirementId}` | Bearer | Edit title, description, category, expectedValue, mandatory, userVerified |
| `DELETE` | `/api/v1/assignments/{assignmentId}/requirements/{requirementId}` | Bearer | Remove a false-positive or unneeded requirement |
| `POST` | `/api/v1/assignments/{assignmentId}/requirements/confirm` | Bearer | Mark requirements reviewed & confirmed by student |

---

## 5. Assignment Analysis & Explainable Reports

| Method | Path | Auth | Description |
|---|---|---|---|
| `POST` | `/api/v1/assignments/{assignmentId}/analyses` | Bearer | Run comparison engine against confirmed requirements and specified/latest `SUBMISSION` document |
| `GET` | `/api/v1/assignments/{assignmentId}/analyses` | Bearer | List analysis history for an assignment |
| `GET` | `/api/v1/analyses/{analysisId}` | Bearer | Get full analysis run with findings, readiness summary, and document evidence references |
| `GET` | `/api/v1/analyses/{analysisId}/report?format=markdown|json` | Bearer | Download explainable report |
| `GET` | `/api/v1/reports` | Bearer | List all analysis reports across current user's assignments |

---

## 6. Dashboard Summary

| Method | Path | Auth | Description |
|---|---|---|---|
| `GET` | `/api/v1/dashboard` | Bearer | Returns recent assignments, upcoming deadlines, recent analysis reports, and summary counters |

---

## 7. Planned Phase 2 & Phase 3 Endpoints

- **Phase 2 (Collaboration & Presentations):**
  - `/api/v1/groups`, `/api/v1/groups/{id}/members`, `/api/v1/groups/{id}/invitations`
  - `/api/v1/assignments/{id}/tasks`, `/api/v1/assignments/{id}/tasks/auto-distribute`
  - `/api/v1/assignments/{id}/presentations/generate`, `/api/v1/presentations/{id}/export`
- **Phase 3 (Academic Quality Tools):**
  - `/api/v1/assignments/{id}/citations/check`
  - `/api/v1/assignments/{id}/similarity/check`
  - `/api/v1/assignments/{id}/revisions`
  - `/api/v1/assignments/{id}/ai-signals` (opt-in; returns `"UNAVAILABLE"` unless a validated model is configured)
