CREATE TABLE payments (
    id               UUID                     PRIMARY KEY,
    sender_account   VARCHAR(34)              NOT NULL,
    receiver_account VARCHAR(34)              NOT NULL,
    amount           NUMERIC(17, 2)           NOT NULL,
    currency         VARCHAR(3)               NOT NULL,
    status           VARCHAR(20)              NOT NULL,
    failure_reason   VARCHAR(255),
    created_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at       TIMESTAMP WITH TIME ZONE NOT NULL,
    version          BIGINT                   NOT NULL DEFAULT 0,

    CONSTRAINT chk_payments_amount_positive CHECK (amount > 0),
    CONSTRAINT chk_payments_accounts_differ CHECK (sender_account <> receiver_account),
    CONSTRAINT chk_payments_status CHECK (status IN ('PENDING', 'COMPLETED', 'FAILED'))
);
