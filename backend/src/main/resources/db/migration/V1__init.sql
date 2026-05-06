-- =====================================================================
-- V1__init.sql
-- NearJobs baseline schema: extensions, enum-style CHECK constraints,
-- core tables, FKs, indexes, triggers. PostgreSQL 16 + PostGIS 3.4.
--
-- Note on enums: we use VARCHAR + CHECK constraints rather than native
-- Postgres ENUM types. This keeps the JPA entity mapping portable
-- (EnumType.STRING) and lets us introduce new enum values via a regular
-- migration instead of a special ALTER TYPE migration.
-- =====================================================================

-- ---- Extensions ----
CREATE EXTENSION IF NOT EXISTS "pgcrypto";
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "postgis";
CREATE EXTENSION IF NOT EXISTS "btree_gin";
CREATE EXTENSION IF NOT EXISTS "pg_trgm";

-- =====================================================================
-- Helpers
-- =====================================================================
CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- =====================================================================
-- users
-- =====================================================================
CREATE TABLE users (
    id                   UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    phone                VARCHAR(15)     UNIQUE NOT NULL,
    email                VARCHAR(255)    UNIQUE,
    password_hash        VARCHAR(255),
    full_name            VARCHAR(120),
    role                 VARCHAR(20)     NOT NULL,
    status               VARCHAR(20)     NOT NULL DEFAULT 'ACTIVE',
    phone_verified       BOOLEAN         NOT NULL DEFAULT FALSE,
    email_verified       BOOLEAN         NOT NULL DEFAULT FALSE,
    profile_picture_url  VARCHAR(500),
    locale               VARCHAR(10)     NOT NULL DEFAULT 'en',
    notification_prefs   JSONB           NOT NULL DEFAULT '{"email":true,"sms":true,"push":false,"in_app":true}'::jsonb,
    created_at           TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    last_login_at        TIMESTAMPTZ,
    CONSTRAINT chk_users_role   CHECK (role   IN ('JOBSEEKER','EMPLOYER','ADMIN')),
    CONSTRAINT chk_users_status CHECK (status IN ('ACTIVE','SUSPENDED','DELETED'))
);
CREATE INDEX idx_users_role           ON users (role);
CREATE INDEX idx_users_status         ON users (status);
CREATE INDEX idx_users_email          ON users (email);
CREATE TRIGGER trg_users_updated_at BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- =====================================================================
-- jobseeker_profiles
-- =====================================================================
CREATE TABLE jobseeker_profiles (
    id                    UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id               UUID         NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    headline              VARCHAR(160),
    bio                   TEXT,
    skills                TEXT[]       NOT NULL DEFAULT ARRAY[]::TEXT[],
    experience_years      INT          NOT NULL DEFAULT 0 CHECK (experience_years >= 0),
    current_location      GEOGRAPHY(POINT, 4326),
    address               VARCHAR(500),
    city                  VARCHAR(120),
    state                 VARCHAR(120),
    country               VARCHAR(120),
    pincode               VARCHAR(20),
    preferred_radius_km   INT          NOT NULL DEFAULT 10 CHECK (preferred_radius_km BETWEEN 1 AND 200),
    preferred_job_types   TEXT[]       NOT NULL DEFAULT ARRAY[]::TEXT[],
    expected_salary_min   NUMERIC(12,2),
    expected_salary_max   NUMERIC(12,2),
    resume_url            VARCHAR(500),
    availability          VARCHAR(20)  NOT NULL DEFAULT 'FLEXIBLE',
    languages             TEXT[]       NOT NULL DEFAULT ARRAY['en']::TEXT[],
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_jobseeker_availability
        CHECK (availability IN ('IMMEDIATE','WITHIN_15_DAYS','WITHIN_30_DAYS','FLEXIBLE')),
    CONSTRAINT chk_jobseeker_salary
        CHECK (expected_salary_min IS NULL OR expected_salary_max IS NULL
               OR expected_salary_max >= expected_salary_min)
);
CREATE INDEX idx_jobseeker_location ON jobseeker_profiles USING GIST (current_location);
CREATE INDEX idx_jobseeker_skills   ON jobseeker_profiles USING GIN (skills);
CREATE INDEX idx_jobseeker_city     ON jobseeker_profiles (city);
CREATE TRIGGER trg_jobseeker_updated_at BEFORE UPDATE ON jobseeker_profiles
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- =====================================================================
-- employer_profiles
-- =====================================================================
CREATE TABLE employer_profiles (
    id                       UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                  UUID         NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    company_name             VARCHAR(200) NOT NULL,
    company_logo_url         VARCHAR(500),
    company_size             VARCHAR(20),
    industry                 VARCHAR(120),
    website                  VARCHAR(255),
    description              TEXT,
    gst_number               VARCHAR(20),
    verified                 BOOLEAN      NOT NULL DEFAULT FALSE,
    verification_documents   JSONB        NOT NULL DEFAULT '[]'::jsonb,
    primary_location         GEOGRAPHY(POINT, 4326),
    address                  VARCHAR(500),
    city                     VARCHAR(120),
    state                    VARCHAR(120),
    country                  VARCHAR(120),
    pincode                  VARCHAR(20),
    created_at               TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at               TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_employer_size
        CHECK (company_size IS NULL OR company_size IN ('SOLO','SMALL','MEDIUM','LARGE','ENTERPRISE'))
);
CREATE INDEX idx_employer_location ON employer_profiles USING GIST (primary_location);
CREATE INDEX idx_employer_verified ON employer_profiles (verified);
CREATE INDEX idx_employer_city     ON employer_profiles (city);
CREATE INDEX idx_employer_company  ON employer_profiles (company_name);
CREATE TRIGGER trg_employer_updated_at BEFORE UPDATE ON employer_profiles
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- =====================================================================
-- jobs
-- =====================================================================
CREATE TABLE jobs (
    id                 UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    employer_id        UUID            NOT NULL REFERENCES employer_profiles(id) ON DELETE CASCADE,
    title              VARCHAR(200)    NOT NULL,
    slug               VARCHAR(220)    NOT NULL UNIQUE,
    description        TEXT            NOT NULL,
    responsibilities   TEXT,
    requirements       TEXT,
    skills_required    TEXT[]          NOT NULL DEFAULT ARRAY[]::TEXT[],
    job_type           VARCHAR(20)     NOT NULL,
    work_mode          VARCHAR(20)     NOT NULL DEFAULT 'ONSITE',
    experience_min     INT             NOT NULL DEFAULT 0  CHECK (experience_min >= 0),
    experience_max     INT             NOT NULL DEFAULT 50 CHECK (experience_max >= experience_min),
    salary_min         NUMERIC(12,2),
    salary_max         NUMERIC(12,2),
    salary_period      VARCHAR(20)     NOT NULL DEFAULT 'MONTHLY',
    currency           VARCHAR(3)      NOT NULL DEFAULT 'INR',
    location           GEOGRAPHY(POINT, 4326) NOT NULL,
    address            VARCHAR(500),
    city               VARCHAR(120),
    state              VARCHAR(120),
    country            VARCHAR(120),
    pincode            VARCHAR(20),
    vacancies          INT             NOT NULL DEFAULT 1 CHECK (vacancies >= 1),
    status             VARCHAR(20)     NOT NULL DEFAULT 'PENDING_REVIEW',
    moderation_notes   TEXT,
    expires_at         TIMESTAMPTZ,
    view_count         BIGINT          NOT NULL DEFAULT 0,
    application_count  INT             NOT NULL DEFAULT 0,
    search_vector      TSVECTOR
                       GENERATED ALWAYS AS (
                           setweight(to_tsvector('simple', coalesce(title, '')), 'A') ||
                           setweight(to_tsvector('simple', coalesce(array_to_string(skills_required, ' '), '')), 'B') ||
                           setweight(to_tsvector('simple', coalesce(description, '')), 'C')
                       ) STORED,
    created_at         TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    published_at       TIMESTAMPTZ,
    CONSTRAINT chk_jobs_type
        CHECK (job_type IN ('FULL_TIME','PART_TIME','CONTRACT','INTERNSHIP','GIG','FREELANCE')),
    CONSTRAINT chk_jobs_work_mode
        CHECK (work_mode IN ('ONSITE','REMOTE','HYBRID')),
    CONSTRAINT chk_jobs_period
        CHECK (salary_period IN ('HOURLY','DAILY','MONTHLY','YEARLY')),
    CONSTRAINT chk_jobs_status
        CHECK (status IN ('DRAFT','PENDING_REVIEW','ACTIVE','PAUSED','CLOSED','REJECTED')),
    CONSTRAINT chk_jobs_salary
        CHECK (salary_min IS NULL OR salary_max IS NULL OR salary_max >= salary_min)
);
CREATE INDEX idx_jobs_location              ON jobs USING GIST (location);
CREATE INDEX idx_jobs_search_vector         ON jobs USING GIN (search_vector);
CREATE INDEX idx_jobs_skills                ON jobs USING GIN (skills_required);
CREATE INDEX idx_jobs_status_published      ON jobs (status, published_at DESC);
CREATE INDEX idx_jobs_employer              ON jobs (employer_id);
CREATE INDEX idx_jobs_city                  ON jobs (city);
CREATE INDEX idx_jobs_expires_at            ON jobs (expires_at) WHERE status = 'ACTIVE';
CREATE INDEX idx_jobs_title_trgm            ON jobs USING GIN (title gin_trgm_ops);
CREATE TRIGGER trg_jobs_updated_at BEFORE UPDATE ON jobs
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- =====================================================================
-- applications
-- =====================================================================
CREATE TABLE applications (
    id               UUID                PRIMARY KEY DEFAULT gen_random_uuid(),
    job_id           UUID                NOT NULL REFERENCES jobs(id) ON DELETE CASCADE,
    jobseeker_id     UUID                NOT NULL REFERENCES jobseeker_profiles(id) ON DELETE CASCADE,
    cover_letter     TEXT,
    resume_url       VARCHAR(500),
    expected_salary  NUMERIC(12,2),
    status           VARCHAR(30)         NOT NULL DEFAULT 'SUBMITTED',
    status_history   JSONB               NOT NULL DEFAULT '[]'::jsonb,
    employer_notes   TEXT,
    applied_at       TIMESTAMPTZ         NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ         NOT NULL DEFAULT NOW(),
    CONSTRAINT uniq_application UNIQUE (job_id, jobseeker_id),
    CONSTRAINT chk_applications_status
        CHECK (status IN ('SUBMITTED','VIEWED','SHORTLISTED','INTERVIEW_SCHEDULED','REJECTED','HIRED','WITHDRAWN'))
);
CREATE INDEX idx_applications_jobseeker      ON applications (jobseeker_id);
CREATE INDEX idx_applications_job            ON applications (job_id);
CREATE INDEX idx_applications_status         ON applications (status);
CREATE INDEX idx_applications_applied_at     ON applications (applied_at DESC);
CREATE TRIGGER trg_applications_updated_at BEFORE UPDATE ON applications
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- Maintain jobs.application_count on insert/delete.
CREATE OR REPLACE FUNCTION sync_application_count()
RETURNS TRIGGER AS $$
BEGIN
    IF TG_OP = 'INSERT' THEN
        UPDATE jobs SET application_count = application_count + 1 WHERE id = NEW.job_id;
    ELSIF TG_OP = 'DELETE' THEN
        UPDATE jobs SET application_count = GREATEST(application_count - 1, 0) WHERE id = OLD.job_id;
    END IF;
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_application_count_ins
    AFTER INSERT ON applications
    FOR EACH ROW EXECUTE FUNCTION sync_application_count();
CREATE TRIGGER trg_application_count_del
    AFTER DELETE ON applications
    FOR EACH ROW EXECUTE FUNCTION sync_application_count();

-- =====================================================================
-- saved_jobs
-- =====================================================================
CREATE TABLE saved_jobs (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    jobseeker_id  UUID         NOT NULL REFERENCES jobseeker_profiles(id) ON DELETE CASCADE,
    job_id        UUID         NOT NULL REFERENCES jobs(id) ON DELETE CASCADE,
    saved_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uniq_saved_job UNIQUE (jobseeker_id, job_id)
);
CREATE INDEX idx_saved_jobs_seeker ON saved_jobs (jobseeker_id);

-- =====================================================================
-- notifications
-- =====================================================================
CREATE TABLE notifications (
    id          UUID                 PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID                 NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type        VARCHAR(40)          NOT NULL,
    title       VARCHAR(200)         NOT NULL,
    body        TEXT,
    payload     JSONB                NOT NULL DEFAULT '{}'::jsonb,
    channel     VARCHAR(20)          NOT NULL DEFAULT 'IN_APP',
    delivered   BOOLEAN              NOT NULL DEFAULT FALSE,
    read_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ          NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_notif_type
        CHECK (type IN ('APPLICATION_RECEIVED','APPLICATION_STATUS_CHANGED','JOB_MATCH',
                        'JOB_APPROVED','JOB_REJECTED','ACCOUNT_VERIFIED','SYSTEM')),
    CONSTRAINT chk_notif_channel
        CHECK (channel IN ('IN_APP','EMAIL','SMS','PUSH'))
);
CREATE INDEX idx_notifications_user_unread
    ON notifications (user_id, created_at DESC)
    WHERE read_at IS NULL;
CREATE INDEX idx_notifications_user_all ON notifications (user_id, created_at DESC);

-- =====================================================================
-- otp_tokens (audit trail; live tokens live in Redis)
-- =====================================================================
CREATE TABLE otp_tokens (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    phone         VARCHAR(15),
    email         VARCHAR(255),
    code_hash     VARCHAR(255) NOT NULL,
    purpose       VARCHAR(20)  NOT NULL,
    attempts      INT          NOT NULL DEFAULT 0,
    max_attempts  INT          NOT NULL DEFAULT 5,
    expires_at    TIMESTAMPTZ  NOT NULL,
    consumed_at   TIMESTAMPTZ,
    ip_address    VARCHAR(45),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_otp_target  CHECK (phone IS NOT NULL OR email IS NOT NULL),
    CONSTRAINT chk_otp_purpose CHECK (purpose IN ('LOGIN','REGISTER','RESET_PASSWORD','VERIFY_EMAIL','VERIFY_PHONE'))
);
CREATE INDEX idx_otp_phone    ON otp_tokens (phone);
CREATE INDEX idx_otp_email    ON otp_tokens (email);
CREATE INDEX idx_otp_expires  ON otp_tokens (expires_at);

-- =====================================================================
-- refresh_tokens
-- =====================================================================
CREATE TABLE refresh_tokens (
    id           UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id      UUID         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash   VARCHAR(255) NOT NULL UNIQUE,
    device_info  VARCHAR(500),
    ip_address   VARCHAR(45),
    expires_at   TIMESTAMPTZ  NOT NULL,
    revoked_at   TIMESTAMPTZ,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_refresh_user      ON refresh_tokens (user_id);
CREATE INDEX idx_refresh_expires   ON refresh_tokens (expires_at);

-- =====================================================================
-- reports
-- =====================================================================
CREATE TABLE reports (
    id           UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
    reporter_id  UUID           NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    target_type  VARCHAR(20)    NOT NULL,
    target_id    UUID           NOT NULL,
    reason       VARCHAR(20)    NOT NULL,
    details      TEXT,
    status       VARCHAR(20)    NOT NULL DEFAULT 'OPEN',
    admin_notes  TEXT,
    resolved_by  UUID           REFERENCES users(id) ON DELETE SET NULL,
    created_at   TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    resolved_at  TIMESTAMPTZ,
    CONSTRAINT chk_reports_target CHECK (target_type IN ('JOB','USER','APPLICATION')),
    CONSTRAINT chk_reports_reason CHECK (reason      IN ('SPAM','FRAUD','INAPPROPRIATE','MISLEADING','OTHER')),
    CONSTRAINT chk_reports_status CHECK (status      IN ('OPEN','REVIEWING','RESOLVED','DISMISSED'))
);
CREATE INDEX idx_reports_status      ON reports (status, created_at);
CREATE INDEX idx_reports_target      ON reports (target_type, target_id);

-- =====================================================================
-- audit_logs (append-only)
-- =====================================================================
CREATE TABLE audit_logs (
    id           BIGSERIAL    PRIMARY KEY,
    actor_id     UUID,
    action       VARCHAR(100) NOT NULL,
    entity_type  VARCHAR(50)  NOT NULL,
    entity_id    UUID,
    changes      JSONB        NOT NULL DEFAULT '{}'::jsonb,
    ip_address   VARCHAR(45),
    user_agent   VARCHAR(500),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_audit_actor    ON audit_logs (actor_id, created_at DESC);
CREATE INDEX idx_audit_entity   ON audit_logs (entity_type, entity_id, created_at DESC);
CREATE INDEX idx_audit_created  ON audit_logs (created_at DESC);
