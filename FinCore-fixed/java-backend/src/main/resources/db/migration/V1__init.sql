-- Woolu core schema. Written to run on PostgreSQL and on H2 (PostgreSQL mode) for tests.

CREATE TABLE institutions (
    id          UUID PRIMARY KEY,
    name        VARCHAR(120) NOT NULL,
    short_code  VARCHAR(10)  NOT NULL UNIQUE,
    type        VARCHAR(30)  NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE members (
    id                   UUID PRIMARY KEY,
    phone                VARCHAR(20)  NOT NULL UNIQUE,
    full_name            VARCHAR(120),
    pin_hash             VARCHAR(100),
    kyc_tier             INTEGER      NOT NULL DEFAULT 1,
    status               VARCHAR(20)  NOT NULL,
    failed_pin_attempts  INTEGER      NOT NULL DEFAULT 0,
    pin_locked_until     TIMESTAMP WITH TIME ZONE,
    created_at           TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at           TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE otp_codes (
    id          UUID PRIMARY KEY,
    phone       VARCHAR(20)  NOT NULL,
    code_hash   VARCHAR(100) NOT NULL,
    expires_at  TIMESTAMP WITH TIME ZONE NOT NULL,
    attempts    INTEGER      NOT NULL DEFAULT 0,
    consumed    BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_otp_phone ON otp_codes (phone, created_at);

CREATE TABLE accounts (
    id               UUID PRIMARY KEY,
    account_number   VARCHAR(20)   NOT NULL UNIQUE,
    member_id        UUID          NOT NULL REFERENCES members (id),
    institution_id   UUID          NOT NULL REFERENCES institutions (id),
    type             VARCHAR(20)   NOT NULL,
    name             VARCHAR(120)  NOT NULL,
    balance          NUMERIC(19,2) NOT NULL DEFAULT 0,
    currency         VARCHAR(3)    NOT NULL DEFAULT 'GMD',
    status           VARCHAR(20)   NOT NULL,
    loan_principal   NUMERIC(19,2),
    next_due_date    DATE,
    next_due_amount  NUMERIC(19,2),
    version          BIGINT        NOT NULL DEFAULT 0,
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT chk_accounts_balance_non_negative CHECK (balance >= 0)
);
CREATE INDEX idx_accounts_member ON accounts (member_id);

CREATE TABLE loan_installments (
    id               UUID PRIMARY KEY,
    loan_account_id  UUID          NOT NULL REFERENCES accounts (id),
    seq              INTEGER       NOT NULL,
    due_date         DATE          NOT NULL,
    amount_due       NUMERIC(19,2) NOT NULL,
    amount_paid      NUMERIC(19,2) NOT NULL DEFAULT 0,
    status           VARCHAR(20)   NOT NULL,
    CONSTRAINT uq_installment_seq UNIQUE (loan_account_id, seq)
);

CREATE TABLE journal_entries (
    id           UUID PRIMARY KEY,
    reference    VARCHAR(40)  NOT NULL UNIQUE,
    type         VARCHAR(30)  NOT NULL,
    description  VARCHAR(255) NOT NULL,
    created_at   TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE ledger_lines (
    id          UUID PRIMARY KEY,
    entry_id    UUID          NOT NULL REFERENCES journal_entries (id),
    account_id  UUID          REFERENCES accounts (id),
    gl_code     VARCHAR(60)   NOT NULL,
    debit       NUMERIC(19,2) NOT NULL DEFAULT 0,
    credit      NUMERIC(19,2) NOT NULL DEFAULT 0,
    CONSTRAINT chk_ledger_one_side CHECK ((debit = 0 AND credit > 0) OR (credit = 0 AND debit > 0))
);
CREATE INDEX idx_ledger_account ON ledger_lines (account_id);

CREATE TABLE transactions (
    id             UUID PRIMARY KEY,
    member_id      UUID          NOT NULL REFERENCES members (id),
    account_id     UUID          NOT NULL REFERENCES accounts (id),
    direction      VARCHAR(5)    NOT NULL,
    type           VARCHAR(30)   NOT NULL,
    amount         NUMERIC(19,2) NOT NULL,
    fee            NUMERIC(19,2) NOT NULL DEFAULT 0,
    balance_after  NUMERIC(19,2),
    counterparty   VARCHAR(120),
    description    VARCHAR(255)  NOT NULL,
    reference      VARCHAR(40)   NOT NULL,
    status         VARCHAR(20)   NOT NULL,
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_transactions_member ON transactions (member_id, created_at);

CREATE TABLE payment_intents (
    id                  UUID PRIMARY KEY,
    reference           VARCHAR(40)   NOT NULL UNIQUE,
    member_id           UUID          NOT NULL REFERENCES members (id),
    account_id          UUID          NOT NULL REFERENCES accounts (id),
    provider            VARCHAR(20)   NOT NULL,
    payer_phone         VARCHAR(20)   NOT NULL,
    amount              NUMERIC(19,2) NOT NULL,
    status              VARCHAR(20)   NOT NULL,
    provider_reference  VARCHAR(80),
    created_at          TIMESTAMP WITH TIME ZONE NOT NULL,
    completed_at        TIMESTAMP WITH TIME ZONE,
    version             BIGINT        NOT NULL DEFAULT 0
);

CREATE TABLE idempotency_records (
    id             UUID PRIMARY KEY,
    member_id      UUID         NOT NULL,
    idem_key       VARCHAR(80)  NOT NULL,
    request_hash   VARCHAR(64)  NOT NULL,
    response_json  VARCHAR(8000),
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uq_idempotency UNIQUE (member_id, idem_key)
);
