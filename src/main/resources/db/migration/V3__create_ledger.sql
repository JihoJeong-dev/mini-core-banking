CREATE SEQUENCE transaction_no_seq
    START WITH 1
    INCREMENT BY 1
    NOCACHE
    NOCYCLE;

CREATE TABLE ledger (
    id              NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    transaction_no              NUMBER          NOT NULL,
    account_id                  NUMBER          NOT NULL,
    type                        VARCHAR2(20)    NOT NULL,
    amount                      NUMBER(19, 0)   NOT NULL,
    balance_after               NUMBER(19, 0)   NOT NULL,
    counterparty_account_id     NUMBER,
    created_at                  TIMESTAMP       DEFAULT SYSTIMESTAMP NOT NULL,

    CONSTRAINT fk_ledger_account
        FOREIGN KEY (account_id) REFERENCES account (id),
    CONSTRAINT fk_ledger_counterparty
        FOREIGN KEY (counterparty_account_id) REFERENCES account (id),
    CONSTRAINT ck_ledger_type
        CHECK (type IN ('DEPOSIT', 'WITHDRAW', 'TRANSFER_IN', 'TRANSFER_OUT')),
    CONSTRAINT ck_ledger_amount_positive
        CHECK (amount > 0),
    CONSTRAINT ck_ledger_balance_after
        CHECK (balance_after >= 0),
    CONSTRAINT ck_ledger_counterparty
        CHECK (
            (type IN ('DEPOSIT', 'WITHDRAW') AND counterparty_account_id IS NULL)
            OR
            (type IN ('TRANSFER_IN', 'TRANSFER_OUT') AND counterparty_account_id IS NOT NULL)
        ),
    CONSTRAINT ck_ledger_no_self_transfer
        CHECK (account_id <> counterparty_account_id)

);

CREATE INDEX idx_ledger_account ON ledger (account_id, created_at);
CREATE INDEX idx_ledger_transaction_no ON ledger (transaction_no);