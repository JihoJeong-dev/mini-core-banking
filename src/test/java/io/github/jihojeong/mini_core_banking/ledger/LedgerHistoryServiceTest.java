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

import java.time.LocalDate;
import java.time.LocalDateTime;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class LedgerHistoryServiceTest {

    @Autowired
    JdbcTemplate jdbcTemplate;

    Account accountA;
    Account accountB;

    //Mapper (거래번호 발급용)
    @Autowired
    LedgerMapper ledgerMapper;

    //Service
    @Autowired
    AccountService accountService;
    @Autowired
    LedgerHistoryService ledgerHistoryService;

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

    //잘못된 입력은 막고, 하루 / 딱 2년은 통과
    @Test
    public void invalid_input_history_test() {

        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 25);

        //기본
        ledgerHistoryService.getHistory(accountA.getAccountNumber(),start,end,HistoryType.ALL,null,null);

        //계좌번호가 null
        assertThrows(IllegalArgumentException.class, () -> {
            ledgerHistoryService.getHistory(null,start,end,HistoryType.ALL,null,null);
        });

        //없는 계좌번호
        assertThrows(IllegalArgumentException.class, () -> {
            ledgerHistoryService.getHistory("000000-00-000000",start,end,HistoryType.ALL,null,null);
        });

        //시작 날짜가 null
        assertThrows(IllegalArgumentException.class, () -> {
            ledgerHistoryService.getHistory(accountA.getAccountNumber(),null,end,HistoryType.ALL,null,null);
        });

        //마지막 날짜가 null
        assertThrows(IllegalArgumentException.class, () -> {
            ledgerHistoryService.getHistory(accountA.getAccountNumber(),start,null,HistoryType.ALL,null,null);
        });

        //시작날 > 마지막날
        assertThrows(IllegalArgumentException.class, () -> {
            ledgerHistoryService.getHistory(accountA.getAccountNumber(),end,start,HistoryType.ALL,null,null);
        });

        //마지막날짜가 2년 + 1일 / 경곗값 테스트
        assertThrows(IllegalArgumentException.class, () -> {
            ledgerHistoryService.getHistory(accountA.getAccountNumber(),start,start.plusYears(2).plusDays(1),HistoryType.ALL,null,null);
        });

        //HistoryType이 NULL
        assertThrows(IllegalArgumentException.class, () -> {
            ledgerHistoryService.getHistory(accountA.getAccountNumber(),start,end,null,null,null);
        });

        //커서 시각만 있음
        assertThrows(IllegalArgumentException.class, () -> {
            ledgerHistoryService.getHistory(accountA.getAccountNumber(),start,end,HistoryType.ALL,start.atStartOfDay(),null);
        });

        //커서 id만 있음
        assertThrows(IllegalArgumentException.class, () -> {
            ledgerHistoryService.getHistory(accountA.getAccountNumber(),start,end,HistoryType.ALL,null,1L);
        });

        //시작날과 마지막 날짜가 동일 -> 통과해야함
        assertDoesNotThrow(() -> {
            ledgerHistoryService.getHistory(accountA.getAccountNumber(),start,start,HistoryType.ALL,null,null);
        });

        //시작날과 마지막날이 2년차이
        assertDoesNotThrow(() -> {
            ledgerHistoryService.getHistory(accountA.getAccountNumber(),start,start.plusYears(2),HistoryType.ALL,null,null);
        });

    }

    //종료일 당일 거래는 나오고, 다음 날 0시 거래는 안 나옴
    @Test
    public void history_period_test() {

        HistoryPage page;

        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 25);

        //안나와야함
        insertLedger(LocalDateTime.of(2026, 11, 30, 23, 59), accountA, "DEPOSIT");
        insertLedger(LocalDateTime.of(2026, 12, 26, 0, 0), accountA, "DEPOSIT");

        //나와야함
        insertLedger(LocalDateTime.of(2026, 12, 25, 23, 59), accountA, "DEPOSIT");
        insertLedger(LocalDateTime.of(2026, 12, 1, 0, 0), accountA, "DEPOSIT");

        page = ledgerHistoryService.getHistory(accountA.getAccountNumber(),start,end,HistoryType.ALL,null,null);

        assertEquals(2,page.getHistories().size());
        assertEquals(LocalDateTime.of(2026, 12, 25, 23, 59), page.getHistories().get(0).getCreatedAt());
        assertEquals(LocalDateTime.of(2026, 12, 1, 0, 0), page.getHistories().get(1).getCreatedAt());

    }

    //화면을 내리면 다음 내역이 이어지는지
    @Test
    public void history_page_test() {

        HistoryPage page;

        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 25);
        LocalDateTime cursorTime;
        Long cursorId;

        for(int i = 0; i < 45; i++) {
            insertLedger(LocalDateTime.of(2026, 12, 1, 0, 0).plusMinutes(i), accountA, "DEPOSIT");
        }

        page = ledgerHistoryService.getHistory(accountA.getAccountNumber(), start, end,HistoryType.ALL,null,null);
        assertEquals(20,page.getHistories().size());
        assertTrue(page.isHasNext());

        cursorTime = page.getHistories().get(page.getHistories().size()-1).getCreatedAt();
        cursorId = page.getHistories().get(page.getHistories().size()-1).getId();

        page = ledgerHistoryService.getHistory(accountA.getAccountNumber(), start, end,HistoryType.ALL,cursorTime,cursorId);
        assertEquals(cursorTime.minusMinutes(1),page.getHistories().get(0).getCreatedAt());
        assertEquals(20,page.getHistories().size());
        assertTrue(page.isHasNext());

        cursorTime = page.getHistories().get(page.getHistories().size()-1).getCreatedAt();
        cursorId = page.getHistories().get(page.getHistories().size()-1).getId();

        page = ledgerHistoryService.getHistory(accountA.getAccountNumber(), start, end,HistoryType.ALL,cursorTime,cursorId);
        assertEquals(cursorTime.minusMinutes(1),page.getHistories().get(0).getCreatedAt());
        assertEquals(5,page.getHistories().size());
        assertFalse(page.isHasNext());

    }

    //꽉 찬 화면이 마지막일 때
    @Test
    public void history_last_page_test() {

        HistoryPage page;

        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 25);

        for(int i = 0; i < 20; i++) {
            insertLedger(LocalDateTime.of(2026, 12, 1, 0, 0).plusMinutes(i), accountA, "DEPOSIT");
        }

        page = ledgerHistoryService.getHistory(accountA.getAccountNumber(), start, end,HistoryType.ALL,null,null);
        assertEquals(20, page.getHistories().size());
        assertFalse(page.isHasNext());
    }

    //입금, 출금 구분
    @Test
    public void history_type_test() {

        HistoryPage page;

        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDateTime.now().toLocalDate().plusDays(1);

        depositWithdrawService.depositService(accountA.getAccountNumber(), 100000L);
        depositWithdrawService.depositService(accountB.getAccountNumber(), 100000L);

        insertLedger(LocalDateTime.of(2026, 12, 1, 0, 0).plusMinutes(1), accountA, "DEPOSIT");
        insertLedger(LocalDateTime.of(2026, 12, 1, 0, 0).plusMinutes(2), accountB, "DEPOSIT");

        insertLedger(LocalDateTime.of(2026, 12, 1, 0, 0).plusMinutes(3), accountA, "WITHDRAW");
        insertLedger(LocalDateTime.of(2026, 12, 1, 0, 0).plusMinutes(4), accountB, "WITHDRAW");

        //A -> B 2번, B -> A 1번 (횟수가 같으면 이체 방향이 바뀌어도 건수가 똑같음)
        transferService.transferService(accountA.getAccountNumber(),accountB.getAccountNumber(),10000L, UUID.randomUUID().toString());
        transferService.transferService(accountA.getAccountNumber(),accountB.getAccountNumber(),10000L, UUID.randomUUID().toString());
        transferService.transferService(accountB.getAccountNumber(),accountA.getAccountNumber(),10000L, UUID.randomUUID().toString());

        //A에 관한 입금 관련 원장
        page = ledgerHistoryService.getHistory(accountA.getAccountNumber(), start, end,HistoryType.DEPOSIT,null,null);
        assertEquals(3,page.getHistories().size());

        //A에 출금에 관한 원장
        page = ledgerHistoryService.getHistory(accountA.getAccountNumber(), start, end,HistoryType.WITHDRAW,null,null);
        assertEquals(3,page.getHistories().size());

        //A에 관한 전부
        page = ledgerHistoryService.getHistory(accountA.getAccountNumber(), start, end,HistoryType.ALL,null,null);
        assertEquals(6,page.getHistories().size());

        //B에 관한 입금 관련 원장
        page = ledgerHistoryService.getHistory(accountB.getAccountNumber(), start, end,HistoryType.DEPOSIT,null,null);
        assertEquals(4,page.getHistories().size());

        //B에 출금에 관한 원장
        page = ledgerHistoryService.getHistory(accountB.getAccountNumber(), start, end,HistoryType.WITHDRAW,null,null);
        assertEquals(2,page.getHistories().size());

        //B에 관한 전부
        page = ledgerHistoryService.getHistory(accountB.getAccountNumber(), start, end,HistoryType.ALL,null,null);
        assertEquals(6,page.getHistories().size());

    }

    //원하는 시각, 계좌, 타입으로 원장 한 줄 넣기
    private void insertLedger(LocalDateTime createdAt, Account account, String type) {

        //이체는 상대 계좌가 꼭 있어야 함 (입금, 출금은 null)
        Long counterpartyId = null;
        if (type.startsWith("TRANSFER")) {
            counterpartyId = account == accountA ? accountB.getId() : accountA.getId();
        }

        jdbcTemplate.update("INSERT INTO ledger (transaction_no, account_id, type, amount, balance_after, counterparty_account_id, created_at) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?)",
                ledgerMapper.nextTransactionNoSeq(), account.getId(), type, 1000L, 1000L, counterpartyId, createdAt);
    }

}
