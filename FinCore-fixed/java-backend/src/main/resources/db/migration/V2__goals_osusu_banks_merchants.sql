-- Savings goals, osusu groups, bank links and merchants (scan to pay).

-- A savings goal is an account of type GOAL with these extra settings.
CREATE TABLE savings_goals (
    account_id         UUID PRIMARY KEY REFERENCES accounts (id),
    target_amount      NUMERIC(19,2) NOT NULL,
    target_date        DATE,
    auto_save_amount   NUMERIC(19,2),
    auto_save_weekday  INTEGER,
    CONSTRAINT chk_goal_target_positive CHECK (target_amount > 0)
);

-- Settings for a savings group (an institution of type SAVINGS_GROUP).
CREATE TABLE osusu_groups (
    institution_id       UUID PRIMARY KEY REFERENCES institutions (id),
    contribution_amount  NUMERIC(19,2) NOT NULL,
    frequency_days       INTEGER       NOT NULL DEFAULT 7
);

-- Who receives the pot, and in which order.
CREATE TABLE osusu_payouts (
    id              UUID PRIMARY KEY,
    institution_id  UUID        NOT NULL REFERENCES institutions (id),
    member_id       UUID        NOT NULL REFERENCES members (id),
    seq             INTEGER     NOT NULL,
    payout_date     DATE        NOT NULL,
    paid_out        BOOLEAN     NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_osusu_payout_seq UNIQUE (institution_id, seq),
    CONSTRAINT uq_osusu_payout_member UNIQUE (institution_id, member_id)
);

-- Bank accounts a member asked to link. Live only once the bank is a partner.
CREATE TABLE bank_links (
    id            UUID PRIMARY KEY,
    member_id     UUID         NOT NULL REFERENCES members (id),
    bank_code     VARCHAR(20)  NOT NULL,
    account_mask  VARCHAR(10)  NOT NULL,
    status        VARCHAR(20)  NOT NULL,
    created_at    TIMESTAMP WITH TIME ZONE NOT NULL
);
CREATE INDEX idx_bank_links_member ON bank_links (member_id);

-- Shops that accept Woolu payments by QR code or shop number.
CREATE TABLE merchants (
    id          UUID PRIMARY KEY,
    code        VARCHAR(10)  NOT NULL UNIQUE,
    name        VARCHAR(120) NOT NULL,
    account_id  UUID         NOT NULL REFERENCES accounts (id),
    status      VARCHAR(20)  NOT NULL,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL
);
