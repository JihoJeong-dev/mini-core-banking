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
