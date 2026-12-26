-- Capture Hub: first version of the schema (CA-14).
-- Diagram and rules: docs/data-model.md. Decisions: ADR-009, ADR-011, ADR-015.

CREATE TABLE organisation (
    id       uuid PRIMARY KEY,
    name     varchar(255) NOT NULL,
    crm_type varchar(20)  NOT NULL CHECK (crm_type IN ('SALESFORCE', 'HUBSPOT', 'ZOHO', 'CSV'))
);

CREATE TABLE admin_user (
    id              uuid PRIMARY KEY,
    organisation_id uuid         NOT NULL REFERENCES organisation (id),
    email           varchar(254) NOT NULL UNIQUE
);

CREATE TABLE crm_connection (
    id               uuid PRIMARY KEY,
    organisation_id  uuid        NOT NULL UNIQUE REFERENCES organisation (id),
    instance_url     varchar(255),
    client_id        varchar(255),
    secret_encrypted bytea       NOT NULL,
    key_id           varchar(50) NOT NULL
);

CREATE TABLE api_key (
    id              uuid PRIMARY KEY,
    organisation_id uuid        NOT NULL REFERENCES organisation (id),
    prefix          varchar(20) NOT NULL,
    key_hash        varchar(64) NOT NULL UNIQUE,
    created_at      timestamptz NOT NULL,
    revoked_at      timestamptz
);

CREATE TABLE event (
    id                   uuid PRIMARY KEY,
    organisation_id      uuid        NOT NULL REFERENCES organisation (id),
    name                 varchar(80) NOT NULL,
    starts_on            date        NOT NULL,
    ends_on              date        NOT NULL,
    time_zone            varchar(64) NOT NULL,
    crm_event_ref        varchar(255),
    invitation_hash      varchar(64) NOT NULL UNIQUE,
    invitation_encrypted bytea       NOT NULL,
    CHECK (ends_on >= starts_on),
    UNIQUE (organisation_id, crm_event_ref)
);

CREATE TABLE scanner_device (
    id                 uuid PRIMARY KEY,
    event_id           uuid        NOT NULL REFERENCES event (id),
    display_name       varchar(80) NOT NULL,
    device_id          uuid        NOT NULL,
    refresh_token_hash varchar(64) UNIQUE,
    revoked_at         timestamptz,
    last_sync_at       timestamptz
);

CREATE TABLE capture (
    id                   uuid PRIMARY KEY,
    client_capture_id    uuid        NOT NULL UNIQUE,
    event_id             uuid        NOT NULL REFERENCES event (id),
    scanner_device_id    uuid        NOT NULL REFERENCES scanner_device (id),
    type                 varchar(20) NOT NULL CHECK (type IN ('LEAD', 'CHECK_IN')),
    source               varchar(20) NOT NULL CHECK (source IN ('QR_VCARD', 'OCR', 'MANUAL')),
    contact              jsonb,
    qualification        jsonb,
    consent_given        boolean,
    consent_text_version varchar(40),
    consent_recorded_at  timestamptz,
    captured_at          timestamptz NOT NULL,
    received_at          timestamptz NOT NULL,
    delivered_at         timestamptz,
    sync_status          varchar(20) NOT NULL
        CHECK (sync_status IN ('RECEIVED', 'IN_CRM', 'READY_TO_EXPORT', 'ERROR')),
    crm_record_id        varchar(255),
    error_reason         varchar(30) CHECK (error_reason IN ('INVALID_DATA', 'DELIVERY_EXPIRED')),
    error                text,
    error_details        jsonb,
    -- A lead always has a complete consent choice (ADR-009, API contract).
    CHECK (type <> 'LEAD' OR (consent_given IS NOT NULL
                              AND consent_text_version IS NOT NULL
                              AND consent_recorded_at IS NOT NULL)),
    -- An error has a reason, and only an error has one.
    CHECK ((sync_status = 'ERROR') = (error_reason IS NOT NULL))
);

CREATE TABLE outbox (
    id              uuid PRIMARY KEY,
    capture_id      uuid        NOT NULL UNIQUE REFERENCES capture (id),
    attempts        integer     NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    next_attempt_at timestamptz NOT NULL,
    last_error      text
);

-- Foreign keys are not indexed by PostgreSQL. These two serve real queries:
-- the captures of an event (console, export) and the sends that are due (ADR-015).
CREATE INDEX idx_capture_event ON capture (event_id);
CREATE INDEX idx_outbox_next_attempt ON outbox (next_attempt_at);