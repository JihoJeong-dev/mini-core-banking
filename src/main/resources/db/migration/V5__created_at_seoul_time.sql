-- DDL을 먼저, 데이터 수정은 마지막에 (Oracle은 DDL이 자동 커밋되므로 중간에 실패해도 시각이 두 번 더해지지 않게)

-- 1. 앞으로 들어오는 시각은 한국 시간으로 (DB 서버 시간대와 상관없이)
ALTER TABLE ledger
    MODIFY created_at DEFAULT (SYSTIMESTAMP AT TIME ZONE 'Asia/Seoul');

ALTER TABLE account
    MODIFY created_at DEFAULT (SYSTIMESTAMP AT TIME ZONE 'Asia/Seoul');

-- 2. 지금까지 UTC로 저장된 시각을 한국 시간으로
UPDATE ledger SET created_at = created_at + INTERVAL '9' HOUR;
UPDATE account SET created_at = created_at + INTERVAL '9' HOUR;
