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
import java.util.UUID;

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

        List<LedgerHistory> testLedger;

        for (int i = 0; i < 20; i++) {
            insertLedger(LocalDateTime.of(2026, 12, 1, 0, 0).plusMinutes(i));
        }

        //예상 0분부터 9분까지
        testLedger = ledgerMapper.findHistory(
                accountA.getId(),LocalDateTime.of(2026, 12, 1, 0, 0),
                LocalDateTime.of(2026, 12, 1, 0, 10), null, null, 100L, null, null
        );

        assertEquals(10, testLedger.size());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 9), testLedger.get(0).getCreatedAt());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), testLedger.get(testLedger.size() - 1).getCreatedAt());

        //예상 0분부터 19분까지
        testLedger = ledgerMapper.findHistory(
                accountA.getId(),LocalDateTime.of(2026, 11, 1, 0, 0),
                LocalDateTime.of(2027, 1, 1, 0, 10), null, null, 100L, null, null
        );

        assertEquals(20, testLedger.size());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 19), testLedger.get(0).getCreatedAt());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), testLedger.get(testLedger.size() - 1).getCreatedAt());

        //예상 10분 부터 19분까지
        testLedger = ledgerMapper.findHistory(
                accountA.getId(),LocalDateTime.of(2026, 12, 1, 0, 10),
                LocalDateTime.of(2026, 12, 1, 0, 20), null, null, 100L, null, null
        );

        assertEquals(10, testLedger.size());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 19), testLedger.get(0).getCreatedAt());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 10), testLedger.get(testLedger.size() - 1).getCreatedAt());

    }

    //시각이 같으면 id 큰 것 먼저
    @Test
    public void same_time_order_test() {

        List<LedgerHistory> testLedger;
        LocalDateTime time = LocalDateTime.of(2026, 12, 1, 0, 0);

        insertLedger(time);
        insertLedger(time);

        for (int i = 0; i < 20; i++) {
            insertLedger(LocalDateTime.of(2026, 12, 1, 0, 10).plusMinutes(i));
        }

        testLedger = ledgerMapper.findHistory(
                accountA.getId(),LocalDateTime.of(2026, 12, 1, 0, 0),
                LocalDateTime.of(2026, 12, 1, 0, 10), null, null, 100L, null, null
        );

        assertEquals(2, testLedger.size());
        assertTrue(testLedger.get(0).getId() > testLedger.get(testLedger.size() - 1).getId());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), testLedger.get(0).getCreatedAt());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), testLedger.get(testLedger.size() - 1).getCreatedAt());

        testLedger = ledgerMapper.findHistory(
                accountA.getId(),LocalDateTime.of(2026, 12, 1, 0, 0),
                LocalDateTime.of(2026, 12, 1, 0, 31), null, null, 100L, null, null
        );

        assertEquals(22, testLedger.size());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 29), testLedger.get(0).getCreatedAt());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), testLedger.get(testLedger.size() - 1).getCreatedAt());

        testLedger = ledgerMapper.findHistory(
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

        List<LedgerHistory> testLedger;
        //실제 거래는 지금 시각으로 찍히므로 앞뒤로 하루씩
        LocalDateTime startTime = LocalDateTime.now().minusDays(1),
                endTime = LocalDateTime.now().plusDays(1);

        //A계좌에 10만원 입금
        depositWithdrawService.depositService(accountA.getAccountNumber(),100000L);
        //A계좌에서 5만원 출금
        depositWithdrawService.withdrawService(accountA.getAccountNumber(),50000L);
        //A->B 로 3만원 이체
        transferService.transferService(accountA.getAccountNumber(),accountB.getAccountNumber(),30000L, UUID.randomUUID().toString());
        //B->A 로 2만원 이체
        transferService.transferService(accountB.getAccountNumber(),accountA.getAccountNumber(),20000L, UUID.randomUUID().toString());

        //A 입금 확인 최근순 : 이체 입금 -> 입금
        testLedger = ledgerMapper.findHistory(accountA.getId(), startTime,endTime,"DEPOSIT","TRANSFER_IN",100L, null, null);
        assertEquals(2, testLedger.size());
        assertEquals("TRANSFER_IN", testLedger.get(0).getType());
        assertEquals(40000L, testLedger.get(0).getBalanceAfter());
        assertEquals("DEPOSIT", testLedger.get(1).getType());
        assertEquals(100000L, testLedger.get(1).getBalanceAfter());

        //A 출금 확인 최근순 : 이체 출금 -> 출금
        testLedger = ledgerMapper.findHistory(accountA.getId(), startTime,endTime,"WITHDRAW","TRANSFER_OUT",100L, null, null);
        assertEquals(2, testLedger.size());
        assertEquals("TRANSFER_OUT", testLedger.get(0).getType());
        assertEquals(20000L, testLedger.get(0).getBalanceAfter());
        assertEquals("WITHDRAW", testLedger.get(1).getType());
        assertEquals(50000L, testLedger.get(1).getBalanceAfter());

        //A 전체 확인
        testLedger = ledgerMapper.findHistory(accountA.getId(), startTime,endTime,null,null,100L, null, null);
        assertEquals(4, testLedger.size());

        //B 입금 확인
        testLedger = ledgerMapper.findHistory(accountB.getId(), startTime,endTime,"DEPOSIT","TRANSFER_IN",100L, null, null);
        assertEquals(1, testLedger.size());
        assertEquals(30000L, testLedger.get(0).getBalanceAfter());

        //B 출금 확인
        testLedger = ledgerMapper.findHistory(accountB.getId(), startTime,endTime,"WITHDRAW","TRANSFER_OUT",100L, null, null);
        assertEquals(1, testLedger.size());
        assertEquals(10000L, testLedger.get(0).getBalanceAfter());

    }

    //정해진 개수만큼만 최근순으로
    @Test
    public void history_row_test() {

        List<LedgerHistory> testLedger;

        LocalDateTime startTime = LocalDateTime.now().minusDays(1),
                endTime = LocalDateTime.now().plusDays(1);

        for (int i = 0; i < 101; i++) {
            depositWithdrawService.depositService(accountA.getAccountNumber(),10000L);
        }

        testLedger = ledgerMapper.findHistory(accountA.getId(), startTime,endTime,null,null,101L, null, null);
        assertTrue(testLedger.get(0).getId() > testLedger.get(1).getId());
        assertEquals(101, testLedger.size());

        testLedger = ledgerMapper.findHistory(accountA.getId(), startTime,endTime,null,null,200L, null, null);
        assertTrue(testLedger.get(0).getId() > testLedger.get(1).getId());
        assertEquals(101, testLedger.size());

        testLedger = ledgerMapper.findHistory(accountA.getId(), startTime,endTime,null,null,21L, null, null);
        assertTrue(testLedger.get(0).getId() > testLedger.get(1).getId());
        assertEquals(21, testLedger.size());

        assertEquals(1010000L,testLedger.get(0).getBalanceAfter());

    }

    //마지막으로 본 내역 다음부터 조회
    @Test
    public void history_cursor_test() {

        List<LedgerHistory> firstPage, secondPage;

        LocalDateTime startTime = LocalDateTime.of(2026, 12, 1, 0, 0),
                endTime = LocalDateTime.of(2026, 12, 25, 0, 0);

        for (int i = 0; i < 101; i++) {
                insertLedger(LocalDateTime.of(2026, 12, 2, 0, 0).minusMinutes(i));
        }
        //B 거래 하나 (A 다음 화면에 나오면 안 됨)
        insertLedger(accountB, LocalDateTime.of(2026, 12, 1, 23, 30));

        firstPage = ledgerMapper.findHistory(accountA.getId(), startTime,endTime,null,null,20L, null, null);

        assertEquals(20, firstPage.size());

        for (LedgerHistory ledger : firstPage) {
            assertEquals(accountA.getId(), ledger.getAccountId());
        }

        assertEquals(LocalDateTime.of(2026, 12, 1, 23, 41), firstPage.get(firstPage.size() - 1).getCreatedAt());

        secondPage = ledgerMapper.findHistory(accountA.getId(), startTime,endTime,null,null,20L, firstPage.get(firstPage.size() - 1).getCreatedAt(), firstPage.get(firstPage.size() - 1).getId());

        assertEquals(20, secondPage.size());
        assertEquals(LocalDateTime.of(2026, 12, 1, 23, 21), secondPage.get(secondPage.size() - 1).getCreatedAt());

        for (LedgerHistory ledger : secondPage) {
            assertEquals(accountA.getId(), ledger.getAccountId());
        }

    }

    //시각이 같으면 id로 이어서 조회
    @Test
    public void same_time_cursor_test() {

        List<LedgerHistory> firstPage, secondPage;

        LocalDateTime startTime = LocalDateTime.of(2026, 12, 1, 0, 0),
                endTime = LocalDateTime.of(2026, 12, 2, 0, 0);

        for (int i = 0; i < 30; i++) {
            insertLedger(LocalDateTime.of(2026, 12, 1, 0, 50));
        }

        firstPage = ledgerMapper.findHistory(accountA.getId(), startTime,endTime,null,null,20L, null, null);

        assertEquals(20, firstPage.size());

        for (LedgerHistory ledger : firstPage) {
            assertEquals(accountA.getId(), ledger.getAccountId());
        }

        secondPage = ledgerMapper.findHistory(accountA.getId(), startTime,endTime,null,null,20L, firstPage.get(firstPage.size() - 1).getCreatedAt(), firstPage.get(firstPage.size() - 1).getId());

        assertEquals(10, secondPage.size());

        for (LedgerHistory ledger : secondPage) {
            assertEquals(accountA.getId(), ledger.getAccountId());
        }

    }

    //상대 이름, 계좌번호 (입금, 출금은 상대 없음)
    @Test
    public void history_counterparty_test() {

        List<LedgerHistory> historyA, historyB;

        //실제 거래는 지금 시각으로 찍히므로 앞뒤로 하루씩
        LocalDateTime startTime = LocalDateTime.now().minusDays(1),
                endTime = LocalDateTime.now().plusDays(1);

        depositWithdrawService.depositService(accountA.getAccountNumber(),500000L);
        transferService.transferService(accountA.getAccountNumber(),accountB.getAccountNumber(),300000L, UUID.randomUUID().toString());

        historyA =  ledgerMapper.findHistory(accountA.getId(), startTime,endTime,null,null,20L, null, null);
        historyB =  ledgerMapper.findHistory(accountB.getId(), startTime,endTime,null,null,20L, null, null);

        assertEquals(accountB.getAccountNumber(), historyA.get(0).getCounterpartyAccountNumber());
        assertEquals(accountB.getOwnerName(), historyA.get(0).getCounterpartyName());
        assertNull(historyA.get(1).getCounterpartyAccountNumber());
        assertNull(historyA.get(1).getCounterpartyName());

        printHistory(historyA);
        printHistory(historyB);

        assertEquals(accountA.getAccountNumber(), historyB.get(0).getCounterpartyAccountNumber());
        assertEquals(accountA.getOwnerName(),historyB.get(0).getCounterpartyName());





    }

    //거래내역 출력
    private void printHistory(List<LedgerHistory> histories) {
        for (LedgerHistory h : histories) {
            System.out.println(h.getId() + " / " + h.getCreatedAt() + " / " + h.getType()
                    + " / " + h.getAmount() + " / " + h.getBalanceAfter()
                    + " / " + h.getCounterpartyName() + " / " + h.getCounterpartyAccountNumber());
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
