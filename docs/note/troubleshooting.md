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