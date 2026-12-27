# 트러블슈팅 기록

## 시퀀스를 두 번 호출했는데 같은 값이 나옴 (2026-12-08)

### 1. 정상 흐름
테스트(@Transactional) → AccountMapper.nextAccountSequence() 호출
→ MyBatis가 XML에서 SQL을 찾음 → Oracle이 account_number_seq.NEXTVAL 실행 → 값 반환.
호출할 때마다 DB에서 1씩 증가한 값이 와야 한다.

### 2. 오류가 난 곳
같은 테스트 안에서 두 번 호출했더니 assertEquals(first + 1, second)가 실패.

### 3. 원인을 찾은 과정
- 일단 assert 문을 주석처리함 -> 코드는 작동, 오류가 뜨지는 않음
- 그러면 first + 1 의 값과 second 의 값이 같아야 하지만 다르다고 의심. 
- println 으로 찍어 보니 두 값이 달랐다.
- 처음에는 DB에서 시퀀스가 제대로 작동하지 않는다고 생각
- 하지만 DB에 들어가서 확인을 해보니 두개의 값이 생성이 돼야 하지만 하나의 값만 생성이 됐음.
- 시퀀스는 작동을 했지만 두번째 호출이 DB에 닿지 않았다.
- Mapper → MyBatis → Oracle 의 프로세스로 돌아가기 때문에 문제는 Mapper, MyBatis 중 하나일거라 추측
- 찾아보니 MyBatis의 1차 캐시 → 원인으로 확인

### 4. 해결
XML의 해당 select에 flushCache="true"를 추가 → 테스트 통과.

### 5. 그렇게 해야 하는 이유
- MyBatis는 SELECT를 실행하기 전에 SqlSession의 캐시에 같은 키가 있는지 먼저 본다.
  키 = 쿼리 id + SQL + 파라미터
- 두 번째 호출은 키가 완전히 같아서 DB에 가지 않고 캐시의 값을 그대로 돌려줬다.
- 테스트의 @Transactional 때문에 트랜잭션 동안 같은 SqlSession을 써서 캐시가 유지됐다.
- NEXTVAL은 호출할 때마다 값이 달라야 하는 쿼리라, 결과를 재사용하면 안 된다.
- SELECT의 flushCache 기본값은 false라 캐시가 비워지지 않는다.
  true로 바꾸면 실행 전에 캐시를 비워서 항상 DB에 간다.
- 참고: 쿼리 id를 다르게 하면 키가 달라져 피할 수는 있지만, 호출 횟수만큼 SQL을 복제해야 하고
  의도가 안 보여서 쓰지 않는다 (우회일 뿐 해결이 아님).
- INSERT/UPDATE/DELETE는 flushCache 기본값이 true라 실행할 때 캐시를 자동으로 비운다.
  비우지 않으면 데이터가 바뀐 뒤에도 캐시된 옛 조회 결과가 반환되기 때문이다.


## Flyway 마이그레이션 실패로 테스트 9개 전부 실패 (2026-12-09)

### 1. 정상 흐름
앱(테스트 컨텍스트)이 뜰 때 Flyway가 이력 테이블을 읽고 아직 적용 안 된 V#를 실행해 성공으로 기록한다. 
그 뒤 스프링 컨텍스트가 올라가고 테스트가 돈다.

### 2. 오류가 난 곳
`./gradlew test`에서 테스트 9개가 전부 `IllegalStateException`으로 실패.
원인 체인을 따라가면 `FlywayMigrateException`(원인 `SQLSyntaxErrorException`)이었다. 
이후 다시 돌렸을 때는 `FlywayValidateException`으로 바뀌었다. 
증상은 테스트에서 났지만 실제 문제는 Flyway와 DB 상태였다.

### 3. 원인 찾은 과정
- V3 파일을 확인하니 sqlplus에서 성공한 내용과 같았다. 파일 문제가 아니라고 판단했다.
- 이력 테이블을 조회하니 V3가 `success` 0으로 남아 있었다.
- 앞서 sqlplus로 미리 만들어 둔 테이블과 시퀀스를 지우지 않은 채 Flyway를 돌린 것이 원인으로 추정된다. 


### 4. 해결
sqlplus로 만든 테이블과 시퀀스를 삭제하고, 실패로 남은 V3 이력 행을 지운 뒤 다시 실행했다.

```sql
DROP TABLE ledger;
DROP SEQUENCE transaction_no_seq;
DELETE FROM "flyway_schema_history" WHERE "version" = '3';
COMMIT;
```

### 5. 이유
- Oracle은 DDL을 롤백하지 못한다. 마이그레이션이 중간에 실패하면 앞 문장의 결과가 남는다.
- Flyway는 실패한 마이그레이션을 이력에 실패로 남기고, 실패 이력이 있으면 다음 실행의 검증에서 진행을 막는다.
- sqlplus로 미리 돌려 본 객체는 Flyway 실행 전에 반드시 지워야 한다.
- 이력 삭제는 개발 DB 정리용이다. 운영에서는 쓰지 않는다.

---

## 이미 통과하던 get_account_not_found가 갑자기 실패 (2026-12-09)

### 1. 정상 흐름
존재하지 않는 계좌번호로 `getAccount`를 호출하면 `IllegalArgumentException`이 발생하고, `assertThrows`가 이를 받아 통과한다.

### 2. 오류가 난 곳
`AccountServiceTest.java:54`의 `assertThrows`가 예외를 받지 못해 `AssertionFailedError`가 났다. 다른 테스트 8개는 통과했다.

### 3. 원인 찾은 과정
- 코드를 바꾼 적이 없는데 실패했으므로 코드가 아니라 데이터를 의심했다.
- 테스트가 "없는 번호"로 쓰는 `999999-99-999999`가 sqlplus 제약 시험에서 내가 만든 테스트 계좌 번호와 같다는 것을 확인했다.

### 4. 해결
시험용 계좌 두 개를 삭제하고 커밋했다.

```sql
DELETE FROM account WHERE account_number IN ('999999-99-999999', '999999-99-999998');
COMMIT;
```

### 5. 이유
시험 데이터에 `ROLLBACK`을 하지 않고 `DROP`을 먼저 실행했다. 
Oracle은 DDL을 실행할 때 앞의 변경을 자동으로 커밋하므로 INSERT가 취소되지 않고 확정되어 DB에 남았다. 
수동으로 DB에 데이터를 넣을 때는 끝나면 반드시 지우고, DDL 전에 롤백 여부를 먼저 정해야 한다.

## 2026-12-11 실제 코드가 src/test에 들어가 있던 문제

- 오류: Account, AccountMapper, AccountService, Ledger, LedgerMapper가 src/test/java에 있었다.
  테스트는 main과 test를 같이 올려서 전부 통과했기 때문에 증상이 없었다.
  앱을 실행하면 이 클래스들이 포함되지 않는다.
- 해결: src/test/java에서 src/main/java로 옮기고 테스트 코드 통과
---

## 계좌번호에 null을 넣었는데 IllegalArgumentException이 아니라 MyBatisSystemException이 남 (2026-12-21)

### 1. 정상 흐름
이체 서비스에 계좌번호를 넘기면 `findByAccountNumber`로 계좌를 조회한다.
→ MyBatis가 `#{accountNumber}` 자리에 값을 넣음 → Oracle이 SELECT 실행 → 계좌 또는 null 반환.
없는 계좌면 `if (sender == null)`에서 `IllegalArgumentException`이 나야 한다.

### 2. 오류가 난 곳
`invalid_account_transfer_test`에서 보내는 계좌번호에 null을 넣은 `assertThrows`가 실패.
기대는 `IllegalArgumentException`, 실제는 `MyBatisSystemException`.
위치는 `TransferService.java:27` (조회 줄), 원인은 `ORA-17004: 열 유형이 부적합합니다`.

### 3. 원인 찾은 과정
- null이면 SQL에서 그냥 결과가 없을 거라고 생각했다.
- if문 안에 print를 찍었더니 null이 출력됨 → if문까지는 들어가니까 예외 종류를 바꿔야 하나 생각
- 그런데 그 null은 같은 테스트의 다른 assertThrows 에서 찍힌 것이었다. (이래서 테스트는 파트별로 해야함)
  null을 넣은 호출은 27번째 줄에서 터져서 if문까지 오지 않았다.
- 그래서 조회 전에 null 검사를 넣기로 함 → 처음에는 조회 아래에 넣어서 여전히 실패 → 조회 위로 올림

### 4. 해결
서비스 맨 처음(조회 전)에 계좌번호 null 검사를 넣고 `IllegalArgumentException`을 던진다.

### 5. 이유
- 에러는 SQL 실행이 아니라 그 전, 값을 넣는 단계(파라미터 바인딩)에서 났다.
  MyBatis는 null의 타입을 몰라서 `JdbcType OTHER`로 넘기고, Oracle 드라이버는 이 타입을 받지 않는다.
  → MyBatis 기본 설정(`jdbcTypeForNull` = OTHER)과 Oracle 드라이버의 조합 문제. MySQL, PostgreSQL 드라이버는 대체로 받아 줘서 0건이 나온다.
  매퍼에서 타입(VARCHAR)을 지정하면 에러 없이 0건이 나온다.
- null 계좌번호는 DB에 물어볼 필요 없이 잘못된 입력이다. DB까지 가서 터지면 원인이 묻힌 예외가 올라오고 예외 기준과도 안 맞다.
  그래서 서비스 입구에서 먼저 막는다.
- 서비스는 호출하는 쪽을 믿지 않는다. 요청에서 필드가 빠지면 null이 들어온다. Controller에서 막아도 서비스에서 한 번 더 막는다(여러 겹 방어).

---

## 원장 2만 줄 조회가 끝나지 않음 (2026-12-27)

### 1. 정상 흐름
대사 쿼리로 계좌마다 마지막 원장의 잔액을 가져와 계좌 잔액과 비교한다.
`id IN (SELECT MAX(id) FROM ledger GROUP BY account_id)` → 괄호 안에서 계좌 10개의 마지막 id를 구함 → 그 원장 10줄만 가져옴.
원장이 2만 줄이 안 돼서 바로 끝나야 한다.

### 2. 오류가 난 곳
sqlplus에서 실행하면 에러 없이 결과가 안 나온다. 같은 서브쿼리가 들어간 쿼리 두 개가 모두 그랬다.

### 3. 원인 찾은 과정
- 처음에는 접속이 끊긴 줄 알고 다시 접속 → 똑같이 멈춤
- `ledger` 통계를 새로 만듦 (`DBMS_STATS.GATHER_TABLE_STATS`) → 같은 쿼리는 여전히 느림
- 실행 계획을 봄 (`EXPLAIN PLAN`) → 새로 세운 계획은 서브쿼리를 한 번만 실행해서 문제없음.
  그런데 `account`는 실제 10줄인데 2줄로 알고 있었음 → 통계가 옛날 것
- 쿼리에 주석을 하나 넣어서 다시 실행 → 바로 끝남

### 4. 해결
`ROW_NUMBER() OVER (PARTITION BY account_id ORDER BY id DESC)`로 번호를 붙이고 1번만 남기도록 바꿨다.
이체 10만 건 뒤에도 대사 전체가 3초 안에 끝났다.

### 5. 이유
- Oracle은 테이블의 줄 수 같은 통계를 보고 실행 방법을 정한다. 테스트가 원장을 지우고 새로 넣어서 통계와 실제가 달랐고, 줄이 적을 때 맞는 방법을 고른 것으로 보인다. (느렸을 때의 계획은 직접 보지 못했다)
- 통계를 새로 만들어도 글자가 똑같은 쿼리는 전에 세운 계획을 한동안 다시 쓸 수 있다. 주석을 넣으면 다른 쿼리로 보고 새로 세운다.
- 테스트는 매번 지우고 새로 넣어서 통계가 늘 안 맞는다. 그래서 통계를 고치는 대신, 원장을 한 번만 읽어서 통계의 영향을 덜 받는 쿼리로 바꿨다.
