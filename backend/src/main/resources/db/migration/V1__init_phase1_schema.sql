CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    role VARCHAR(32) NOT NULL DEFAULT 'STUDENT',
    institution VARCHAR(200),
    ai_consent_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    ai_detection_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE assignments (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title VARCHAR(255) NOT NULL,
    course_code VARCHAR(64),
    description TEXT,
    due_date TIMESTAMP WITH TIME ZONE,
    status VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    requirements_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_assignments_owner ON assignments(owner_id);
CREATE INDEX idx_assignments_due_date ON assignments(due_date);

CREATE TABLE documents (
    id UUID PRIMARY KEY,
    assignment_id UUID NOT NULL REFERENCES assignments(id) ON DELETE CASCADE,
    uploaded_by UUID NOT NULL REFERENCES users(id),
    document_role VARCHAR(32) NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    stored_key VARCHAR(512) NOT NULL UNIQUE,
    content_type VARCHAR(128) NOT NULL,
    file_format VARCHAR(16) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    sha256_checksum VARCHAR(64) NOT NULL,
    version_number INTEGER NOT NULL DEFAULT 1,
    parse_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    parse_error TEXT,
    extracted_text TEXT,
    word_count INTEGER,
    page_count INTEGER,
    figure_count INTEGER,
    table_count INTEGER,
    reference_count INTEGER,
    detected_citation_style VARCHAR(32),
    metadata_json TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_documents_assignment ON documents(assignment_id);
CREATE INDEX idx_documents_role ON documents(assignment_id, document_role);

CREATE TABLE document_sections (
    id UUID PRIMARY KEY,
    document_id UUID NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    section_order INTEGER NOT NULL,
    heading VARCHAR(300) NOT NULL,
    heading_level INTEGER NOT NULL DEFAULT 1,
    page_number INTEGER,
    paragraph_start INTEGER NOT NULL DEFAULT 0,
    paragraph_end INTEGER NOT NULL DEFAULT 0,
    word_count INTEGER NOT NULL DEFAULT 0,
    content_text TEXT NOT NULL
);

CREATE INDEX idx_document_sections_doc ON document_sections(document_id, section_order);

CREATE TABLE requirement_items (
    id UUID PRIMARY KEY,
    assignment_id UUID NOT NULL REFERENCES assignments(id) ON DELETE CASCADE,
    source_document_id UUID REFERENCES documents(id) ON DELETE SET NULL,
    category VARCHAR(48) NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    source_quote TEXT,
    source_page INTEGER,
    expected_value VARCHAR(255),
    mandatory BOOLEAN NOT NULL DEFAULT TRUE,
    extraction_source VARCHAR(32) NOT NULL DEFAULT 'RULE_ENGINE',
    user_verified BOOLEAN NOT NULL DEFAULT FALSE,
    display_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_requirement_items_assignment ON requirement_items(assignment_id, display_order);

CREATE TABLE analysis_runs (
    id UUID PRIMARY KEY,
    assignment_id UUID NOT NULL REFERENCES assignments(id) ON DELETE CASCADE,
    requirement_document_id UUID REFERENCES documents(id) ON DELETE SET NULL,
    submission_document_id UUID NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    triggered_by UUID NOT NULL REFERENCES users(id),
    status VARCHAR(32) NOT NULL,
    engine_version VARCHAR(32) NOT NULL,
    met_count INTEGER NOT NULL DEFAULT 0,
    partially_met_count INTEGER NOT NULL DEFAULT 0,
    not_met_count INTEGER NOT NULL DEFAULT 0,
    manual_review_count INTEGER NOT NULL DEFAULT 0,
    unable_to_determine_count INTEGER NOT NULL DEFAULT 0,
    summary_text TEXT,
    disclaimer_text TEXT NOT NULL,
    started_at TIMESTAMP WITH TIME ZONE NOT NULL,
    completed_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX idx_analysis_runs_assignment ON analysis_runs(assignment_id, started_at);

CREATE TABLE requirement_findings (
    id UUID PRIMARY KEY,
    analysis_run_id UUID NOT NULL REFERENCES analysis_runs(id) ON DELETE CASCADE,
    requirement_item_id UUID REFERENCES requirement_items(id) ON DELETE SET NULL,
    requirement_title VARCHAR(255) NOT NULL,
    requirement_category VARCHAR(48) NOT NULL,
    status VARCHAR(32) NOT NULL,
    check_method VARCHAR(64) NOT NULL,
    explanation TEXT NOT NULL,
    evidence_excerpt TEXT,
    evidence_page INTEGER,
    evidence_heading VARCHAR(300),
    evidence_paragraph_index INTEGER,
    recommendation TEXT,
    ai_assisted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_requirement_findings_run ON requirement_findings(analysis_run_id);
