CREATE TABLE project_groups (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    course_code VARCHAR(64),
    description TEXT,
    assignment_id UUID REFERENCES assignments(id) ON DELETE SET NULL,
    due_date TIMESTAMP WITH TIME ZONE,
    created_by UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_project_groups_creator ON project_groups(created_by);
CREATE INDEX idx_project_groups_assignment ON project_groups(assignment_id);

CREATE TABLE group_members (
    id UUID PRIMARY KEY,
    group_id UUID NOT NULL REFERENCES project_groups(id) ON DELETE CASCADE,
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    member_name VARCHAR(150) NOT NULL,
    member_email VARCHAR(255) NOT NULL,
    role VARCHAR(32) NOT NULL DEFAULT 'MEMBER',
    preferred_focus VARCHAR(120),
    availability_hours INTEGER NOT NULL DEFAULT 6,
    joined_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_group_member_email UNIQUE (group_id, member_email)
);

CREATE INDEX idx_group_members_group ON group_members(group_id);
CREATE INDEX idx_group_members_user ON group_members(user_id);
CREATE INDEX idx_group_members_email ON group_members(member_email);

CREATE TABLE group_tasks (
    id UUID PRIMARY KEY,
    group_id UUID NOT NULL REFERENCES project_groups(id) ON DELETE CASCADE,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    status VARCHAR(32) NOT NULL DEFAULT 'TODO',
    priority VARCHAR(16) NOT NULL DEFAULT 'MEDIUM',
    estimated_hours DOUBLE PRECISION NOT NULL DEFAULT 2.0,
    assignee_member_id UUID REFERENCES group_members(id) ON DELETE SET NULL,
    due_date TIMESTAMP WITH TIME ZONE,
    source_requirement_id UUID REFERENCES requirement_items(id) ON DELETE SET NULL,
    approved BOOLEAN NOT NULL DEFAULT TRUE,
    display_order INTEGER NOT NULL DEFAULT 0,
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_group_tasks_group ON group_tasks(group_id, status);
CREATE INDEX idx_group_tasks_assignee ON group_tasks(assignee_member_id);

CREATE TABLE task_comments (
    id UUID PRIMARY KEY,
    task_id UUID NOT NULL REFERENCES group_tasks(id) ON DELETE CASCADE,
    author_id UUID NOT NULL REFERENCES users(id),
    author_name VARCHAR(150) NOT NULL,
    body TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_task_comments_task ON task_comments(task_id, created_at);

CREATE TABLE task_activity_logs (
    id UUID PRIMARY KEY,
    group_id UUID NOT NULL REFERENCES project_groups(id) ON DELETE CASCADE,
    task_id UUID REFERENCES group_tasks(id) ON DELETE SET NULL,
    actor_name VARCHAR(150) NOT NULL,
    action_summary VARCHAR(500) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_task_activity_group ON task_activity_logs(group_id, created_at);

CREATE TABLE presentation_plans (
    id UUID PRIMARY KEY,
    group_id UUID NOT NULL REFERENCES project_groups(id) ON DELETE CASCADE,
    assignment_id UUID REFERENCES assignments(id) ON DELETE SET NULL,
    source_document_id UUID REFERENCES documents(id) ON DELETE SET NULL,
    title VARCHAR(255) NOT NULL,
    total_duration_minutes INTEGER NOT NULL DEFAULT 12,
    practice_checklist_json TEXT NOT NULL,
    created_by UUID NOT NULL REFERENCES users(id),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_presentation_plans_group ON presentation_plans(group_id);

CREATE TABLE presentation_segments (
    id UUID PRIMARY KEY,
    plan_id UUID NOT NULL REFERENCES presentation_plans(id) ON DELETE CASCADE,
    segment_order INTEGER NOT NULL,
    member_id UUID REFERENCES group_members(id) ON DELETE SET NULL,
    speaker_name VARCHAR(150) NOT NULL,
    section_title VARCHAR(255) NOT NULL,
    topics_json TEXT NOT NULL,
    speaking_notes TEXT NOT NULL,
    transition_cue TEXT,
    allocated_seconds INTEGER NOT NULL DEFAULT 180,
    source_section_heading VARCHAR(300),
    source_page INTEGER
);

CREATE INDEX idx_presentation_segments_plan ON presentation_segments(plan_id, segment_order);
