# SubmitCheck Database Schema

SubmitCheck uses **PostgreSQL 16** with **Flyway** versioned migrations (`backend/src/main/resources/db/migration/`).

## 1. Entity Relationship Overview

```mermaid
erDiagram
    users ||--o{ assignments : owns
    assignments ||--o{ documents : contains
    documents ||--o{ document_sections : parsed_into
    assignments ||--o{ requirement_items : defines
    documents ||--o{ requirement_items : extracted_from
    assignments ||--o{ analysis_runs : evaluated_by
    analysis_runs ||--o{ requirement_findings : produces
    requirement_items ||--o{ requirement_findings : checked_in

    users ||--o{ group_members : participates_in
    groups ||--o{ group_members : has
    groups ||--o{ assignments : manages
    assignments ||--o{ group_tasks : tracks
    assignments ||--o{ presentation_plans : plans
```

## 2. Phase 1 Tables (`V1__init_phase1_schema.sql`)

### `users`
| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `UUID` | `PK` | Application-generated UUID |
| `email` | `VARCHAR(255)` | `UNIQUE NOT NULL` | Normalized lowercase |
| `password_hash` | `VARCHAR(255)` | `NOT NULL` | BCrypt hash |
| `full_name` | `VARCHAR(150)` | `NOT NULL` | Display name |
| `role` | `VARCHAR(32)` | `NOT NULL DEFAULT 'STUDENT'` | `STUDENT`, `LECTURER`, `ADMIN` |
| `institution` | `VARCHAR(200)` | `NULL` | Optional university name |
| `ai_consent_enabled` | `BOOLEAN` | `NOT NULL DEFAULT FALSE` | Opt-in gate for external AI providers |
| `ai_detection_enabled` | `BOOLEAN` | `NOT NULL DEFAULT FALSE` | Opt-in gate for experimental AI signals |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL` | |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL` | |

### `assignments`
| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `UUID` | `PK` | |
| `owner_id` | `UUID` | `FK -> users(id) ON DELETE CASCADE` | Creator/owner |
| `title` | `VARCHAR(255)` | `NOT NULL` | Assignment title |
| `course_code` | `VARCHAR(64)` | `NULL` | e.g., `CS301` |
| `description` | `TEXT` | `NULL` | Optional notes |
| `due_date` | `TIMESTAMPTZ` | `NULL` | Deadline |
| `status` | `VARCHAR(32)` | `NOT NULL DEFAULT 'DRAFT'` | `DRAFT`, `REQUIREMENTS_REVIEW`, `READY_FOR_ANALYSIS`, `ANALYZED`, `SUBMITTED` |
| `requirements_confirmed` | `BOOLEAN` | `NOT NULL DEFAULT FALSE` | Set true after student reviews requirements |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL` | |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL` | |

### `documents`
| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `UUID` | `PK` | |
| `assignment_id` | `UUID` | `FK -> assignments(id) ON DELETE CASCADE` | |
| `uploaded_by` | `UUID` | `FK -> users(id)` | |
| `document_role` | `VARCHAR(32)` | `NOT NULL` | `REQUIREMENT`, `SUBMISSION` |
| `original_filename` | `VARCHAR(255)` | `NOT NULL` | Sanitized display name |
| `stored_key` | `VARCHAR(512)` | `NOT NULL UNIQUE` | Opaque object storage key |
| `content_type` | `VARCHAR(128)` | `NOT NULL` | Verified MIME type |
| `file_format` | `VARCHAR(16)` | `NOT NULL` | `PDF`, `DOCX`, `PPTX`, `TXT`, `MP4` |
| `file_size_bytes` | `BIGINT` | `NOT NULL` | |
| `sha256_checksum` | `VARCHAR(64)` | `NOT NULL` | Deduplication & integrity |
| `version_number` | `INTEGER` | `NOT NULL DEFAULT 1` | Supports revision history |
| `parse_status` | `VARCHAR(32)` | `NOT NULL DEFAULT 'PENDING'` | `PENDING`, `PARSED`, `FAILED` |
| `parse_error` | `TEXT` | `NULL` | Actionable parse failure reason |
| `extracted_text` | `TEXT` | `NULL` | Normalized extracted text |
| `word_count` | `INTEGER` | `NULL` | Computed word count |
| `page_count` | `INTEGER` | `NULL` | Pages / slides count |
| `figure_count` | `INTEGER` | `NULL` | Detected figures / images |
| `table_count` | `INTEGER` | `NULL` | Detected tables |
| `reference_count` | `INTEGER` | `NULL` | Detected reference entries |
| `detected_citation_style` | `VARCHAR(32)` | `NULL` | `APA_7`, `MLA_9`, `IEEE`, `HARVARD`, `UNKNOWN` |
| `metadata_json` | `TEXT` | `NULL` | Format-specific metadata (e.g., MP4 duration/codec, fonts) |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL` | |

### `document_sections`
| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `UUID` | `PK` | |
| `document_id` | `UUID` | `FK -> documents(id) ON DELETE CASCADE` | |
| `section_order` | `INTEGER` | `NOT NULL` | Order in document |
| `heading` | `VARCHAR(300)` | `NOT NULL` | Extracted heading or slide title |
| `heading_level` | `INTEGER` | `NOT NULL DEFAULT 1` | 1–6 |
| `page_number` | `INTEGER` | `NULL` | Starting page / slide number |
| `paragraph_start` | `INTEGER` | `NOT NULL DEFAULT 0` | Starting paragraph index |
| `paragraph_end` | `INTEGER` | `NOT NULL DEFAULT 0` | Ending paragraph index |
| `word_count` | `INTEGER` | `NOT NULL DEFAULT 0` | Words inside section |
| `content_text` | `TEXT` | `NOT NULL` | Section body text |

### `requirement_items`
| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `UUID` | `PK` | |
| `assignment_id` | `UUID` | `FK -> assignments(id) ON DELETE CASCADE` | |
| `source_document_id` | `UUID` | `FK -> documents(id) ON DELETE SET NULL` | File A reference |
| `category` | `VARCHAR(48)` | `NOT NULL` | `REQUIRED_SECTION`, `WORD_COUNT`, `CITATION_STYLE`, `MIN_REFERENCES`, `FORMATTING`, `DIAGRAM_OR_TABLE`, `RUBRIC_CRITERION`, `LEARNING_OBJECTIVE`, `SUBMISSION_INSTRUCTION`, `PRESENTATION`, `DEADLINE`, `OTHER` |
| `title` | `VARCHAR(255)` | `NOT NULL` | Short requirement label |
| `description` | `TEXT` | `NOT NULL` | Full requirement statement |
| `source_quote` | `TEXT` | `NULL` | Verbatim quote from File A |
| `source_page` | `INTEGER` | `NULL` | Page in File A |
| `expected_value` | `VARCHAR(255)` | `NULL` | Structured target (e.g., `APA_7`, `min:1500,max:2500`, `min:10`) |
| `mandatory` | `BOOLEAN` | `NOT NULL DEFAULT TRUE` | Required vs optional |
| `extraction_source` | `VARCHAR(32)` | `NOT NULL DEFAULT 'RULE_ENGINE'` | `RULE_ENGINE`, `AI_ASSISTED`, `USER_MANUAL` |
| `user_verified` | `BOOLEAN` | `NOT NULL DEFAULT FALSE` | Confirmed during review |
| `display_order` | `INTEGER` | `NOT NULL DEFAULT 0` | |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL` | |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL` | |

### `analysis_runs`
| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `UUID` | `PK` | |
| `assignment_id` | `UUID` | `FK -> assignments(id) ON DELETE CASCADE` | |
| `requirement_document_id` | `UUID` | `FK -> documents(id) ON DELETE SET NULL` | |
| `submission_document_id` | `UUID` | `FK -> documents(id) ON DELETE CASCADE` | |
| `triggered_by` | `UUID` | `FK -> users(id)` | |
| `status` | `VARCHAR(32)` | `NOT NULL` | `PENDING`, `RUNNING`, `COMPLETED`, `FAILED` |
| `engine_version` | `VARCHAR(32)` | `NOT NULL` | e.g., `deterministic-1.0` |
| `met_count` | `INTEGER` | `NOT NULL DEFAULT 0` | |
| `partially_met_count` | `INTEGER` | `NOT NULL DEFAULT 0` | |
| `not_met_count` | `INTEGER` | `NOT NULL DEFAULT 0` | |
| `manual_review_count` | `INTEGER` | `NOT NULL DEFAULT 0` | |
| `unable_to_determine_count` | `INTEGER` | `NOT NULL DEFAULT 0` | |
| `summary_text` | `TEXT` | `NULL` | Plain-language readiness summary |
| `disclaimer_text` | `TEXT` | `NOT NULL` | Non-guarantee academic disclaimer |
| `started_at` | `TIMESTAMPTZ` | `NOT NULL` | |
| `completed_at` | `TIMESTAMPTZ` | `NULL` | |

### `requirement_findings`
| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `UUID` | `PK` | |
| `analysis_run_id` | `UUID` | `FK -> analysis_runs(id) ON DELETE CASCADE` | |
| `requirement_item_id` | `UUID` | `FK -> requirement_items(id) ON DELETE SET NULL` | |
| `requirement_title` | `VARCHAR(255)` | `NOT NULL` | Snapshot at run time |
| `requirement_category` | `VARCHAR(48)` | `NOT NULL` | Snapshot at run time |
| `status` | `VARCHAR(32)` | `NOT NULL` | `MET`, `PARTIALLY_MET`, `NOT_MET`, `NEEDS_MANUAL_REVIEW`, `UNABLE_TO_DETERMINE` |
| `check_method` | `VARCHAR(64)` | `NOT NULL` | e.g., `SECTION_DEPTH_CHECK`, `WORD_COUNT_BOUNDS` |
| `explanation` | `TEXT` | `NOT NULL` | What was checked and why |
| `evidence_excerpt` | `TEXT` | `NULL` | Quote from File B |
| `evidence_page` | `INTEGER` | `NULL` | Page/slide in File B |
| `evidence_heading` | `VARCHAR(300)` | `NULL` | Matched heading in File B |
| `evidence_paragraph_index` | `INTEGER` | `NULL` | Paragraph index in File B |
| `recommendation` | `TEXT` | `NULL` | Actionable improvement step |
| `ai_assisted` | `BOOLEAN` | `NOT NULL DEFAULT FALSE` | Distinguishes verified rule checks from AI suggestions |

## 3. Planned Phase 2 & Phase 3 Migrations

- **`V2__groups_tasks_presentations.sql` (Phase 2):** `groups`, `group_members`, `group_invitations`, `group_tasks`, `task_comments`, `task_attachments`, `presentation_plans`, `presentation_segments`, `rehearsal_sessions`.
- **`V3__citations_similarity_history.sql` (Phase 3):** `citation_issues`, `similarity_runs`, `similarity_matches`, `authorized_corpus_documents`, `document_revisions`, `ai_signal_runs`.
