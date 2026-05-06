-- =====================================================================
-- V2__seed_admin.sql
-- Idempotent seed: a single bootstrap admin user. Password fallback is
-- intentionally NULL so the admin must use OTP for the first login. The
-- phone is +911234567890 for local development; staging/prod overrides
-- this user via a manual SQL run with a real phone number.
-- =====================================================================

INSERT INTO users (id, phone, email, full_name, role, status, phone_verified, email_verified)
VALUES (
    '00000000-0000-0000-0000-000000000001',
    '+911234567890',
    'admin@nearjobs.local',
    'NearJobs Administrator',
    'ADMIN',
    'ACTIVE',
    TRUE,
    TRUE
)
ON CONFLICT (phone) DO NOTHING;
