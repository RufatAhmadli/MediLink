-- identity-service schema: clinics and labs, their subscriptions, doctors, patients, logins.
-- Ids are readable strings assigned by the application (e.g. 'org-bcc', 'pt-elshad').

CREATE TABLE organizations (
    id          varchar(40)  PRIMARY KEY,
    type        varchar(16)  NOT NULL CHECK (type IN ('CLINIC', 'LAB')),
    name        varchar(200) NOT NULL,
    short_name  varchar(80)  NOT NULL,
    area        varchar(80)  NOT NULL,
    address     varchar(300) NOT NULL,
    phone       varchar(40)  NOT NULL,
    created_at  timestamptz  NOT NULL,
    updated_at  timestamptz  NOT NULL
);

CREATE TABLE subscriptions (
    id                 varchar(40)   PRIMARY KEY,
    organization_id    varchar(40)   NOT NULL REFERENCES organizations (id),
    plan               varchar(16)   NOT NULL CHECK (plan IN ('STARTER', 'PRO', 'ENTERPRISE')),
    status             varchar(16)   NOT NULL CHECK (status IN ('TRIAL', 'ACTIVE', 'PAST_DUE', 'CANCELLED')),
    monthly_price_azn  numeric(10,2) NOT NULL CHECK (monthly_price_azn >= 0),
    started_at         timestamptz   NOT NULL,
    current_period_end timestamptz   NOT NULL,
    cancelled_at       timestamptz,
    created_at         timestamptz   NOT NULL,
    updated_at         timestamptz   NOT NULL,
    CONSTRAINT subscriptions_period_valid CHECK (current_period_end > started_at),
    CONSTRAINT subscriptions_cancel_consistent CHECK ((status = 'CANCELLED') = (cancelled_at IS NOT NULL))
);
-- At most one live subscription per organization; cancelled ones stay as billing history.
CREATE UNIQUE INDEX subscriptions_one_live_per_org ON subscriptions (organization_id) WHERE status <> 'CANCELLED';

CREATE TABLE practitioners (
    id               varchar(40)  PRIMARY KEY,
    organization_id  varchar(40)  NOT NULL REFERENCES organizations (id),
    name             varchar(200) NOT NULL,
    sex              varchar(8)   NOT NULL CHECK (sex IN ('MALE', 'FEMALE')),
    specialty        varchar(80)  NOT NULL,
    languages        text[]       NOT NULL DEFAULT '{}',
    bio              text         NOT NULL DEFAULT '',
    years_experience integer      NOT NULL CHECK (years_experience >= 0),
    created_at       timestamptz  NOT NULL,
    updated_at       timestamptz  NOT NULL
);
CREATE INDEX practitioners_organization_idx ON practitioners (organization_id);

CREATE TABLE patients (
    id          varchar(40)  PRIMARY KEY,
    name        varchar(200) NOT NULL,
    birth_date  date         NOT NULL,
    sex         varchar(8)   NOT NULL CHECK (sex IN ('MALE', 'FEMALE')),
    phone       varchar(40)  NOT NULL UNIQUE,
    email       varchar(254) UNIQUE,
    identifier  varchar(20)  NOT NULL UNIQUE,
    area        varchar(80)  NOT NULL,
    created_at  timestamptz  NOT NULL,
    updated_at  timestamptz  NOT NULL
);

CREATE TABLE user_accounts (
    id               varchar(40)  PRIMARY KEY,
    email            varchar(254) NOT NULL UNIQUE CHECK (email = lower(email)),
    password_hash    varchar(100) NOT NULL,
    role             varchar(16)  NOT NULL CHECK (role IN ('PATIENT', 'DOCTOR', 'LAB_STAFF')),
    display_name     varchar(200) NOT NULL,
    patient_id       varchar(40)  UNIQUE REFERENCES patients (id),
    practitioner_id  varchar(40)  UNIQUE REFERENCES practitioners (id),
    organization_id  varchar(40)  REFERENCES organizations (id),
    enabled          boolean      NOT NULL DEFAULT true,
    last_login_at    timestamptz,
    created_at       timestamptz  NOT NULL,
    updated_at       timestamptz  NOT NULL,
    -- Each role is linked to exactly what it needs, nothing else.
    CONSTRAINT user_accounts_role_links CHECK (
        (role = 'PATIENT'   AND patient_id IS NOT NULL AND practitioner_id IS NULL     AND organization_id IS NULL)
     OR (role = 'DOCTOR'    AND patient_id IS NULL     AND practitioner_id IS NOT NULL AND organization_id IS NOT NULL)
     OR (role = 'LAB_STAFF' AND patient_id IS NULL     AND practitioner_id IS NULL     AND organization_id IS NOT NULL)
    )
);

CREATE TABLE refresh_tokens (
    id          varchar(40)  PRIMARY KEY,
    user_id     varchar(40)  NOT NULL REFERENCES user_accounts (id) ON DELETE CASCADE,
    token_hash  varchar(64)  NOT NULL UNIQUE,
    family_id   varchar(40)  NOT NULL,
    expires_at  timestamptz  NOT NULL,
    revoked_at  timestamptz,
    created_at  timestamptz  NOT NULL,
    updated_at  timestamptz  NOT NULL
);
CREATE INDEX refresh_tokens_user_idx ON refresh_tokens (user_id);
CREATE INDEX refresh_tokens_family_idx ON refresh_tokens (family_id);
