CREATE TABLE transfer_idempotency (
    idempotency_key             VARCHAR2(36)    PRIMARY KEY,
    transaction_no              NUMBER          NOT NULL,
    created_at                  TIMESTAMP       DEFAULT (SYSTIMESTAMP AT TIME ZONE 'Asia/Seoul') NOT NULL
);
