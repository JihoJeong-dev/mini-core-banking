-- 1. 계좌 상태 허용값 고정
ALTER TABLE account
    ADD CONSTRAINT ck_account_status CHECK (status IN ('ACTIVE', 'SUSPENDED', 'CLOSED'));

-- 2. 거래번호 시퀀스 캐시 사용 (빈 번호는 롤백으로 어차피 생김)
ALTER SEQUENCE transaction_no_seq CACHE 20;

-- 3. 한 거래번호 안에서 같은 계좌는 한 줄만
ALTER TABLE ledger
    ADD CONSTRAINT uk_ledger_txn_account UNIQUE (transaction_no, account_id);

-- 4. 위 유일 제약의 인덱스가 transaction_no로 시작해서 기존 인덱스는 중복
DROP INDEX idx_ledger_transaction_no;