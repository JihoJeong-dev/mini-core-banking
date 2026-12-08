CREATE TABLE account (
    id              NUMBER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    account_number  VARCHAR2(20)  NOT NULL UNIQUE,
    owner_name      VARCHAR2(50)  NOT NULL,
    balance         NUMBER(19, 0) DEFAULT 0 NOT NULL,
    status          VARCHAR2(10)  DEFAULT 'ACTIVE' NOT NULL,
    created_at      TIMESTAMP     DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT ck_account_balance_non_negative CHECK (balance >= 0)
);