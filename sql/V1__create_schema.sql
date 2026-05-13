-- ============================================================
-- CertGen DB (CLEAN + HIBERNATE FRIENDLY)
-- PostgreSQL 14+
-- ============================================================

CREATE SCHEMA IF NOT EXISTS certgen;
SET search_path TO certgen, public;

-- ============================================================
-- EXTENSIONS
-- ============================================================
CREATE EXTENSION IF NOT EXISTS "pgcrypto";
CREATE EXTENSION IF NOT EXISTS "unaccent";

-- ============================================================
-- USERS
-- ============================================================
CREATE TABLE users (
                       id BIGSERIAL PRIMARY KEY,
                       login VARCHAR(64) NOT NULL UNIQUE,
                       password_hash VARCHAR(255) NOT NULL,
                       full_name VARCHAR(200) NOT NULL,
                       email VARCHAR(200),

                       role VARCHAR(20) NOT NULL DEFAULT 'OPERATOR',
                       is_active BOOLEAN NOT NULL DEFAULT TRUE,
                       must_change_password BOOLEAN NOT NULL DEFAULT FALSE,

                       last_login_at TIMESTAMPTZ,
                       created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                       updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ============================================================
-- EVENTS
-- ============================================================
CREATE TABLE events (
                        id BIGSERIAL PRIMARY KEY,
                        name VARCHAR(200) NOT NULL,
                        slug VARCHAR(250) NOT NULL UNIQUE,
                        event_date DATE,
                        location VARCHAR(200),
                        description TEXT,
                        output_path TEXT,

                        status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

                        created_by BIGINT REFERENCES users(id) ON DELETE SET NULL,

                        created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                        updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_events_status ON events(status);
CREATE INDEX idx_events_slug ON events(slug);

-- ============================================================
-- TEMPLATES
-- ============================================================
CREATE TABLE templates (
                           id BIGSERIAL PRIMARY KEY,
                           event_id BIGINT REFERENCES events(id) ON DELETE RESTRICT,

                           name VARCHAR(200) NOT NULL,
                           doc_type VARCHAR(20) NOT NULL,
                           file_format VARCHAR(10) NOT NULL,

                           file_path TEXT NOT NULL,
                           file_size_bytes BIGINT,

                           version INTEGER NOT NULL DEFAULT 1,
                           is_active BOOLEAN NOT NULL DEFAULT TRUE,
                           has_placeholders BOOLEAN NOT NULL DEFAULT FALSE,

                           placeholder_map TEXT,

                           uploaded_by BIGINT REFERENCES users(id) ON DELETE SET NULL,

                           created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                           updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_templates_event_id ON templates(event_id);
CREATE INDEX idx_templates_doc_type ON templates(doc_type);

-- ============================================================
-- PARTICIPANTS
-- ============================================================
CREATE TABLE participants (
                              id BIGSERIAL PRIMARY KEY,
                              last_name VARCHAR(60) NOT NULL,
                              first_name VARCHAR(60) NOT NULL,
                              middle_name VARCHAR(60),

                              university VARCHAR(200),
                              city VARCHAR(100),
                              faculty VARCHAR(200),

                              created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                              updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                              CONSTRAINT uq_participant_name
                                  UNIQUE (last_name, first_name, middle_name, university)
);

CREATE INDEX idx_participants_name ON participants(last_name, first_name);

-- ============================================================
-- GENERATION LOG
-- ============================================================
CREATE TABLE generation_log (
                                id BIGSERIAL PRIMARY KEY,

                                event_id BIGINT NOT NULL REFERENCES events(id),
                                template_id BIGINT REFERENCES templates(id),
                                participant_id BIGINT REFERENCES participants(id),

                                doc_type VARCHAR(20) NOT NULL,
                                output_format VARCHAR(5) NOT NULL,

                                output_path TEXT,
                                file_name VARCHAR(300),

                                status VARCHAR(10) NOT NULL,

                                error_message TEXT,

                                version INTEGER NOT NULL DEFAULT 1,

                                batch_id UUID,

                                generated_by BIGINT REFERENCES users(id),

                                generated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_genlog_event_id ON generation_log(event_id);
CREATE INDEX idx_genlog_participant ON generation_log(participant_id);
CREATE INDEX idx_genlog_batch_id ON generation_log(batch_id);
CREATE INDEX idx_genlog_status ON generation_log(status);

-- ============================================================
-- BATCH JOBS
-- ============================================================
CREATE TABLE batch_jobs (
                            id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

                            event_id BIGINT NOT NULL REFERENCES events(id),
                            template_id BIGINT REFERENCES templates(id),

                            total_count INTEGER NOT NULL DEFAULT 0,
                            success_count INTEGER NOT NULL DEFAULT 0,
                            error_count INTEGER NOT NULL DEFAULT 0,
                            skipped_count INTEGER NOT NULL DEFAULT 0,

                            output_format VARCHAR(5) NOT NULL,

                            source_file TEXT,

                            status VARCHAR(20) NOT NULL DEFAULT 'PENDING',

                            started_by BIGINT REFERENCES users(id),

                            started_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                            finished_at TIMESTAMPTZ
);

CREATE INDEX idx_batch_jobs_event ON batch_jobs(event_id);
CREATE INDEX idx_batch_jobs_started_at ON batch_jobs(started_at DESC);

-- ============================================================
-- APP SETTINGS
-- ============================================================
CREATE TABLE app_settings (
                              key VARCHAR(100) PRIMARY KEY,
                              value TEXT NOT NULL,
                              description VARCHAR(300),

                              updated_by BIGINT REFERENCES users(id),
                              updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                              created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ============================================================
-- SYSTEM LOG
-- ============================================================
CREATE TABLE system_log (
                            id BIGSERIAL PRIMARY KEY,

                            level VARCHAR(10) NOT NULL,
                            logger_name VARCHAR(200),
                            message TEXT NOT NULL,
                            stack_trace TEXT,

                            user_id BIGINT REFERENCES users(id),

                            created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_syslog_level ON system_log(level);
CREATE INDEX idx_syslog_created_at ON system_log(created_at DESC);

-- ============================================================
-- TRIGGERS (updated_at)
-- ============================================================
CREATE OR REPLACE FUNCTION update_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_users_updated
    BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

CREATE TRIGGER trg_events_updated
    BEFORE UPDATE ON events
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

CREATE TRIGGER trg_templates_updated
    BEFORE UPDATE ON templates
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

CREATE TRIGGER trg_participants_updated
    BEFORE UPDATE ON participants
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

-- ============================================================
-- DEFAULT SETTINGS
-- ============================================================
INSERT INTO app_settings (key, value, description) VALUES
                                                       ('output.root.path', './output', 'Output folder'),
                                                       ('batch.thread.pool.size', '4', 'Thread pool size'),
                                                       ('log.retention.days', '90', 'Log retention'),
                                                       ('template.placeholder.fullname', '{{ФИО}}', 'Full name placeholder'),
                                                       ('template.placeholder.event', '{{МЕРОПРИЯТИЕ}}', 'Event placeholder')
    ON CONFLICT (key) DO NOTHING;