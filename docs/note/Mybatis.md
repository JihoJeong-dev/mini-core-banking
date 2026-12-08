

트랜잭션 안에서는 MyBatis가 같은 SQL+같은 파라미터의 SELECT 결과를 재사용한다. 
NEXTVAL처럼 실행할 때마다 DB 상태가 바뀌는 SELECT는 flushCache="true"로 캐시를 끄고 매번 DB에 보내야 한다.
