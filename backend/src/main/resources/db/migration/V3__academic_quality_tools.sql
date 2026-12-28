CREATE TABLE citation_checks (
    id UUID PRIMARY KEY,
    assignment_id UUID NOT NULL REFERENCES assignments(id) ON DELETE CASCADE,
    document_id UUID NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    target_style VARCHAR(32) NOT NULL,
    harvard_variant VARCHAR(120),
    in_text_count INTEGER NOT NULL DEFAULT 0,
    reference_count INTEGER NOT NULL DEFAULT 0,
    issue_count INTEGER NOT NULL DEFAULT 0,
    issues_json TEXT NOT NULL,
    disclaimer_text TEXT NOT NULL,
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_citation_checks_assignment ON citation_checks(assignment_id, created_at);

CREATE TABLE authorized_corpus_documents (
    id UUID PRIMARY KEY,
    owner_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    assignment_id UUID REFERENCES assignments(id) ON DELETE CASCADE,
    title VARCHAR(255) NOT NULL,
    source_label VARCHAR(255) NOT NULL,
    content_text TEXT NOT NULL,
    word_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_authorized_corpus_owner ON authorized_corpus_documents(owner_id);

CREATE TABLE similarity_checks (
    id UUID PRIMARY KEY,
    assignment_id UUID NOT NULL REFERENCES assignments(id) ON DELETE CASCADE,
    source_document_id UUID NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    compared_document_count INTEGER NOT NULL DEFAULT 0,
    overall_similarity_percent DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    exact_match_count INTEGER NOT NULL DEFAULT 0,
    near_duplicate_count INTEGER NOT NULL DEFAULT 0,
    matches_json TEXT NOT NULL,
    scope_description TEXT NOT NULL,
    disclaimer_text TEXT NOT NULL,
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_similarity_checks_assignment ON similarity_checks(assignment_id, created_at);

CREATE TABLE document_revision_notes (
    id UUID PRIMARY KEY,
    assignment_id UUID NOT NULL REFERENCES assignments(id) ON DELETE CASCADE,
    document_id UUID NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    author_id UUID NOT NULL REFERENCES users(id),
    author_name VARCHAR(150) NOT NULL,
    note_text TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_revision_notes_doc ON document_revision_notes(document_id, created_at);
