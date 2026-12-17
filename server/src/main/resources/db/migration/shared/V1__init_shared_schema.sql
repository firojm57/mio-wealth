-- ==========================================================
-- Mio Wealth Master/Shared Database Schema (public schema)
-- ==========================================================

-- 1. Master User Identity & Tenant Mapping
CREATE TABLE IF NOT EXISTS user_login (
    id VARCHAR(36) NOT NULL PRIMARY KEY,
    user_id VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    tenant_schema VARCHAR(64) NOT NULL UNIQUE,
    email VARCHAR(150) NOT NULL,
    password_changed_at TIMESTAMPTZ,        -- tokens issued before this moment are refused
    reset_token_hash CHAR(64) UNIQUE,       -- SHA-256 hex of the one open reset link's secret
    reset_token_expires_at TIMESTAMPTZ,
    consented_at TIMESTAMPTZ NOT NULL,      -- when the user accepted the terms and privacy notice at sign-up
    consent_version VARCHAR(20) NOT NULL,   -- which version of those texts (app.legal.version)
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);

-- User IDs are unique whatever their letter case ("Firoj" and "firoj" are one account)
CREATE UNIQUE INDEX IF NOT EXISTS ux_user_login_user_id_lower ON user_login (lower(user_id));
CREATE UNIQUE INDEX IF NOT EXISTS ux_user_login_email_lower ON user_login (lower(email));
