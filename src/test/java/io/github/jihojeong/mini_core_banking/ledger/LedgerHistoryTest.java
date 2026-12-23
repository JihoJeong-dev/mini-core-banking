package io.github.jihojeong.mini_core_banking.ledger;

import io.github.jihojeong.mini_core_banking.account.Account;
import io.github.jihojeong.mini_core_banking.account.AccountService;
import io.github.jihojeong.mini_core_banking.account.DepositWithdrawService;
import io.github.jihojeong.mini_core_banking.transfer.TransferService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class LedgerHistoryTest {

    @Autowired
    JdbcTemplate jdbcTemplate;

    Account accountA;
    Account accountB;

    //Mapper
    @Autowired
    LedgerMapper ledgerMapper;

    //Service
    @Autowired
    AccountService accountService;
    @Autowired
    DepositWithdrawService depositWithdrawService;
    @Autowired
    TransferService transferService;


    @BeforeEach
    public void setUp() {

        //테이블 데이터 삭제
        jdbcTemplate.update("DELETE from ledger");
        jdbcTemplate.update("DELETE from account");

        accountA = accountService.open("클로드");
        accountB = accountService.open("지호");
    }

    @Test
    public void testFindByAccountDate() {

        List<Ledger> testLedger;

        for (int i = 0; i < 20; i++) {
            insertLedger(LocalDateTime.of(2026, 12, 1, 0, 0).plusMinutes(i));
        }

        System.out.println("-----------------------첫번째 테스트-----------------------");
        //예상 0분부터 9분까지
        testLedger = ledgerMapper.findByAccountDate(
                accountA.getId(),LocalDateTime.of(2026, 12, 1, 0, 0),
                LocalDateTime.of(2026, 12, 1, 0, 10), null, null, 100L, null, null
        );

        assertEquals(10, testLedger.size());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 9), testLedger.get(0).getCreatedAt());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), testLedger.get(testLedger.size() - 1).getCreatedAt());

        for (Ledger ledger : testLedger) {
            System.out.println("ID : " + ledger.getId() + " 계좌번호 : " + ledger.getAccountId() + " 시각 : " + ledger.getCreatedAt());
        }

        System.out.println("-----------------------두번째 테스트-----------------------");
        //예상 0분부터 19분까지
        testLedger = ledgerMapper.findByAccountDate(
                accountA.getId(),LocalDateTime.of(2026, 11, 1, 0, 0),
                LocalDateTime.of(2027, 1, 1, 0, 10), null, null, 100L, null, null
        );

        assertEquals(20, testLedger.size());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 19), testLedger.get(0).getCreatedAt());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), testLedger.get(testLedger.size() - 1).getCreatedAt());

        for (Ledger ledger : testLedger) {
            System.out.println("ID : " + ledger.getId() + " 계좌번호 : " + ledger.getAccountId() + " 시각 : " + ledger.getCreatedAt());
        }

        System.out.println("-----------------------세번째 테스트-----------------------");
        //예상 10분 부터 19분까지
        testLedger = ledgerMapper.findByAccountDate(
                accountA.getId(),LocalDateTime.of(2026, 12, 1, 0, 10),
                LocalDateTime.of(2026, 12, 1, 0, 20), null, null, 100L, null, null
        );

        assertEquals(10, testLedger.size());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 19), testLedger.get(0).getCreatedAt());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 10), testLedger.get(testLedger.size() - 1).getCreatedAt());

        for (Ledger ledger : testLedger) {
            System.out.println("ID : " + ledger.getId() + " 계좌번호 : " + ledger.getAccountId() + " 시각 : " + ledger.getCreatedAt());
        }



    }

    //시각이 같으면 id 큰 것 먼저
    @Test
    public void same_time_order_test() {

        List<Ledger> testLedger;
        LocalDateTime time = LocalDateTime.of(2026, 12, 1, 0, 0);

        insertLedger(time);
        insertLedger(time);

        for (int i = 0; i < 20; i++) {
            insertLedger(LocalDateTime.of(2026, 12, 1, 0, 10).plusMinutes(i));
        }

        testLedger = ledgerMapper.findByAccountDate(
                accountA.getId(),LocalDateTime.of(2026, 12, 1, 0, 0),
                LocalDateTime.of(2026, 12, 1, 0, 10), null, null, 100L, null, null
        );

        assertEquals(2, testLedger.size());
        assertTrue(testLedger.get(0).getId() > testLedger.get(testLedger.size() - 1).getId());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), testLedger.get(0).getCreatedAt());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), testLedger.get(testLedger.size() - 1).getCreatedAt());

        testLedger = ledgerMapper.findByAccountDate(
                accountA.getId(),LocalDateTime.of(2026, 12, 1, 0, 0),
                LocalDateTime.of(2026, 12, 1, 0, 31), null, null, 100L, null, null
        );

        assertEquals(22, testLedger.size());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 29), testLedger.get(0).getCreatedAt());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), testLedger.get(testLedger.size() - 1).getCreatedAt());

        testLedger = ledgerMapper.findByAccountDate(
                accountA.getId(),LocalDateTime.of(2026, 12, 1, 0, 0),
                LocalDateTime.of(2026, 12, 1, 0, 11), null, null, 100L, null, null
        );

        assertEquals(3, testLedger.size());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 10), testLedger.get(0).getCreatedAt());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), testLedger.get(testLedger.size() - 1).getCreatedAt());






    }

    //입금, 출금 구분 조회 (이체 포함)
    @Test
    public void history_type_test() {

        List<Ledger> testLedger;
        //실제 거래는 지금 시각으로 찍히므로 앞뒤로 하루씩
        LocalDateTime startTime = LocalDateTime.now().minusDays(1),
                endTime = LocalDateTime.now().plusDays(1);

        //A계좌에 10만원 입금
        depositWithdrawService.depositService(accountA.getAccountNumber(),100000L);
        //A계좌에서 5만원 출금
        depositWithdrawService.withdrawService(accountA.getAccountNumber(),50000L);
        //A->B 로 3만원 이체
        transferService.transferService(accountA.getAccountNumber(),accountB.getAccountNumber(),30000L);
        //B->A 로 2만원 이체
        transferService.transferService(accountB.getAccountNumber(),accountA.getAccountNumber(),20000L);

        //A 입금 확인 최근순 : 이체 입금 -> 입금
        testLedger = ledgerMapper.findByAccountDate(accountA.getId(), startTime,endTime,"DEPOSIT","TRANSFER_IN",100L, null, null);
        assertEquals(2, testLedger.size());
        assertEquals("TRANSFER_IN", testLedger.get(0).getType());
        assertEquals(40000L, testLedger.get(0).getBalanceAfter());
        assertEquals("DEPOSIT", testLedger.get(1).getType());
        assertEquals(100000L, testLedger.get(1).getBalanceAfter());

        //A 출금 확인 최근순 : 이체 출금 -> 출금
        testLedger = ledgerMapper.findByAccountDate(accountA.getId(), startTime,endTime,"WITHDRAW","TRANSFER_OUT",100L, null, null);
        assertEquals(2, testLedger.size());
        assertEquals("TRANSFER_OUT", testLedger.get(0).getType());
        assertEquals(20000L, testLedger.get(0).getBalanceAfter());
        assertEquals("WITHDRAW", testLedger.get(1).getType());
        assertEquals(50000L, testLedger.get(1).getBalanceAfter());

        //A 전체 확인
        testLedger = ledgerMapper.findByAccountDate(accountA.getId(), startTime,endTime,null,null,100L, null, null);
        assertEquals(4, testLedger.size());

        //B 입금 확인
        testLedger = ledgerMapper.findByAccountDate(accountB.getId(), startTime,endTime,"DEPOSIT","TRANSFER_IN",100L, null, null);
        assertEquals(1, testLedger.size());
        assertEquals(30000L, testLedger.get(0).getBalanceAfter());

        //B 출금 확인
        testLedger = ledgerMapper.findByAccountDate(accountB.getId(), startTime,endTime,"WITHDRAW","TRANSFER_OUT",100L, null, null);
        assertEquals(1, testLedger.size());
        assertEquals(10000L, testLedger.get(0).getBalanceAfter());

    }

    //정해진 개수만큼만 최근순으로
    @Test
    public void history_row_test() {

        List<Ledger> testLedger;

        LocalDateTime startTime = LocalDateTime.now().minusDays(1),
                endTime = LocalDateTime.now().plusDays(1);

        for (int i = 0; i < 101; i++) {
            depositWithdrawService.depositService(accountA.getAccountNumber(),10000L);
        }

        testLedger = ledgerMapper.findByAccountDate(accountA.getId(), startTime,endTime,null,null,101L, null, null);
        assertTrue(testLedger.get(0).getId() > testLedger.get(1).getId());
        assertEquals(101, testLedger.size());

        testLedger = ledgerMapper.findByAccountDate(accountA.getId(), startTime,endTime,null,null,200L, null, null);
        assertTrue(testLedger.get(0).getId() > testLedger.get(1).getId());
        assertEquals(101, testLedger.size());

        testLedger = ledgerMapper.findByAccountDate(accountA.getId(), startTime,endTime,null,null,21L, null, null);
        assertTrue(testLedger.get(0).getId() > testLedger.get(1).getId());
        assertEquals(21, testLedger.size());

        assertEquals(1010000L,testLedger.get(0).getBalanceAfter());

    }

    //마지막으로 본 내역 다음부터 조회
    @Test
    public void history_cursor_test() {

        List<Ledger> firstPage, secondPage;

        LocalDateTime startTime = LocalDateTime.of(2026, 12, 1, 0, 0),
                endTime = LocalDateTime.of(2026, 12, 25, 0, 0);

        for (int i = 0; i < 101; i++) {
                insertLedger(LocalDateTime.of(2026, 12, 2, 0, 0).minusMinutes(i));
        }
        //B 거래 하나 (A 다음 화면에 나오면 안 됨)
        insertLedger(accountB, LocalDateTime.of(2026, 12, 1, 23, 30));

        firstPage = ledgerMapper.findByAccountDate(accountA.getId(), startTime,endTime,null,null,20L, null, null);

        assertEquals(20, firstPage.size());

        int i = 1;
        for (Ledger ledger : firstPage) {
            System.out.println(i + "번째 : " + "ID : " + ledger.getId() + " 계좌번호 : " + ledger.getAccountId() + " 시각 : " + ledger.getCreatedAt());
            assertEquals(accountA.getId(), ledger.getAccountId());
            i++;
        }

        assertEquals(LocalDateTime.of(2026, 12, 1, 23, 41), firstPage.get(firstPage.size() - 1).getCreatedAt());

        System.out.println("-----------------------------첫번째 테스트 완료-----------------------------");
        i = 1;
        secondPage = ledgerMapper.findByAccountDate(accountA.getId(), startTime,endTime,null,null,20L, firstPage.get(firstPage.size() - 1).getCreatedAt(), firstPage.get(firstPage.size() - 1).getId());

        assertEquals(20, secondPage.size());
        assertEquals(LocalDateTime.of(2026, 12, 1, 23, 21), secondPage.get(secondPage.size() - 1).getCreatedAt());

        for (Ledger ledger : secondPage) {
            System.out.println(i + "번째 : " + "ID : " + ledger.getId() + " 계좌번호 : " + ledger.getAccountId() + " 시각 : " + ledger.getCreatedAt());
            assertEquals(accountA.getId(), ledger.getAccountId());
            i++;
        }

    }

    //시각이 같으면 id로 이어서 조회
    @Test
    public void same_time_cursor_test() {

        List<Ledger> firstPage, secondPage;

        LocalDateTime startTime = LocalDateTime.of(2026, 12, 1, 0, 0),
                endTime = LocalDateTime.of(2026, 12, 2, 0, 0);

        for (int i = 0; i < 30; i++) {
            insertLedger(LocalDateTime.of(2026, 12, 1, 0, 50));
        }

        firstPage = ledgerMapper.findByAccountDate(accountA.getId(), startTime,endTime,null,null,20L, null, null);

        assertEquals(20, firstPage.size());

        int i = 1;
        for (Ledger ledger : firstPage) {
            System.out.println(i + "번째 : " + "ID : " + ledger.getId() + " 계좌번호 : " + ledger.getAccountId() + " 시각 : " + ledger.getCreatedAt());
            assertEquals(accountA.getId(), ledger.getAccountId());
            i++;
        }

        secondPage = ledgerMapper.findByAccountDate(accountA.getId(), startTime,endTime,null,null,20L, firstPage.get(firstPage.size() - 1).getCreatedAt(), firstPage.get(firstPage.size() - 1).getId());

        assertEquals(10, secondPage.size());

        i = 1;
        for (Ledger ledger : secondPage) {
            System.out.println(i + "번째 : " + "ID : " + ledger.getId() + " 계좌번호 : " + ledger.getAccountId() + " 시각 : " + ledger.getCreatedAt());
            assertEquals(accountA.getId(), ledger.getAccountId());
            i++;
        }

    }

    //원하는 시각으로 A 입금 원장 한 줄 넣기
    private void insertLedger(LocalDateTime createdAt) {
        insertLedger(accountA, createdAt);
    }

    //계좌를 골라서 넣기
    private void insertLedger(Account account, LocalDateTime createdAt) {
        jdbcTemplate.update("INSERT INTO ledger (transaction_no, account_id, type, amount, balance_after, created_at) " +
                        "VALUES (?, ?, ?, ?, ?, ?)",
                ledgerMapper.nextTransactionNoSeq(), account.getId(), "DEPOSIT", 1000L, 1000L, createdAt);
    }

}
