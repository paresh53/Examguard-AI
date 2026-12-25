CREATE TABLE questions (
  id UUID PRIMARY KEY,
  tenant_id UUID NOT NULL REFERENCES tenants(id),
  exam_id UUID NOT NULL REFERENCES exams(id) ON DELETE CASCADE,
  prompt TEXT NOT NULL,
  options JSONB NOT NULL DEFAULT '[]'::jsonb,
  correct_option INTEGER NOT NULL CHECK (correct_option >= 0),
  points INTEGER NOT NULL DEFAULT 1 CHECK (points > 0),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_questions_exam ON questions(tenant_id, exam_id, created_at);

CREATE TABLE candidates (
  id UUID PRIMARY KEY,
  tenant_id UUID NOT NULL REFERENCES tenants(id),
  full_name VARCHAR(160) NOT NULL,
  email VARCHAR(254) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (tenant_id, email)
);
CREATE INDEX idx_candidates_tenant ON candidates(tenant_id, created_at DESC);

CREATE TABLE exam_sessions (
  id UUID PRIMARY KEY,
  tenant_id UUID NOT NULL REFERENCES tenants(id),
  exam_id UUID NOT NULL REFERENCES exams(id),
  candidate_id UUID NOT NULL REFERENCES candidates(id),
  status VARCHAR(24) NOT NULL DEFAULT 'INVITED' CHECK (status IN ('INVITED','IN_PROGRESS','SUBMITTED','REVIEW_REQUIRED')),
  started_at TIMESTAMPTZ,
  submitted_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_sessions_tenant_exam ON exam_sessions(tenant_id, exam_id, created_at DESC);

CREATE TABLE proctoring_events (
  id UUID PRIMARY KEY,
  tenant_id UUID NOT NULL REFERENCES tenants(id),
  session_id UUID NOT NULL REFERENCES exam_sessions(id) ON DELETE CASCADE,
  event_type VARCHAR(48) NOT NULL,
  severity VARCHAR(16) NOT NULL CHECK (severity IN ('INFO','LOW','MEDIUM','HIGH')),
  details TEXT,
  review_status VARCHAR(20) NOT NULL DEFAULT 'PENDING' CHECK (review_status IN ('PENDING','CONFIRMED','DISMISSED')),
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_proctoring_tenant_status ON proctoring_events(tenant_id, review_status, created_at DESC);
