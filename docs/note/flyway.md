12월 8일 
CREATE SEQUENCE account_number_seq
START WITH 1
INCREMENT BY 1
MAXVALUE 999999
NOCACHE
NOCYCLE;

@Test
void next_account_sequence_increases() {
Long first = accountMapper.nextAccountSequence();
Long second = accountMapper.nextAccountSequence();
assertEquals(first + 1, second);
}

assertEquals 함수에서 테스트가 실패하는 현상을 발견해
프린트를 찍어 숫자가 늘어나지 않는 현상을 발견함.