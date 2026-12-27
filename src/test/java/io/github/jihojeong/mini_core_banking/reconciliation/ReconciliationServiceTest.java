package io.github.jihojeong.mini_core_banking.reconciliation;

import io.github.jihojeong.mini_core_banking.account.Account;
import io.github.jihojeong.mini_core_banking.account.AccountService;
import io.github.jihojeong.mini_core_banking.account.DepositWithdrawService;
import io.github.jihojeong.mini_core_banking.transfer.TransferService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class ReconciliationServiceTest {

    @Autowired
    JdbcTemplate jdbcTemplate;

    Account accountA;
    Account accountB;

    //Service
    @Autowired
    AccountService accountService;
    @Autowired
    DepositWithdrawService depositWithdrawService;
    @Autowired
    TransferService transferService;
    @Autowired
    ReconciliationService reconciliationService;


    @BeforeEach
    public void setUp() {

        //테이블 데이터 삭제
        jdbcTemplate.update("DELETE from transfer_idempotency");
        jdbcTemplate.update("DELETE from ledger");
        jdbcTemplate.update("DELETE from account");

        accountA = accountService.open("클로드");
        accountB = accountService.open("지호");

        depositWithdrawService.depositService(accountA.getAccountNumber(), 100000L);
        depositWithdrawService.depositService(accountB.getAccountNumber(), 50000L);

        //A -> B 30000 이체 (A 70000, B 80000)
        transferService.transferService(accountA.getAccountNumber(), accountB.getAccountNumber(), 30000L, UUID.randomUUID().toString());

        //깨뜨리기 전에는 정상
        assertTrue(reconciliationService.reconcile().isMatched());
    }

    //1. 짝이 안 맞는 이체
    @Test
    public void transfer_mismatch_test() {

        jdbcTemplate.update("DELETE FROM LEDGER WHERE type = 'TRANSFER_IN'");

        ReconciliationResult reconciliationResult = reconciliationService.reconcile();
        assertEquals(1L, reconciliationResult.getTransferMismatches().size());
        assertEquals(1L, reconciliationResult.getLastBalanceMismatches().size());
        assertEquals(1L, reconciliationResult.getSumBalanceMismatches().size());

        assertEquals(1, reconciliationResult.getTransferMismatches().get(0).getLedgerCount());
        assertEquals(-30000L, reconciliationResult.getTransferMismatches().get(0).getDifference());

    }

    //2. 잔액 != 마지막 원장의 balance_after
    @Test
    public void last_balance_mismatch_test() {

        jdbcTemplate.update("UPDATE LEDGER SET balance_after = 0 WHERE type = 'TRANSFER_IN'");

        ReconciliationResult reconciliationResult = reconciliationService.reconcile();
        assertEquals(0L, reconciliationResult.getTransferMismatches().size());
        assertEquals(1L, reconciliationResult.getLastBalanceMismatches().size());
        assertEquals(0L, reconciliationResult.getSumBalanceMismatches().size());

        assertEquals(0L, reconciliationResult.getLastBalanceMismatches().get(0).getLedgerBalance());

    }

    //3. 잔액 != 원장을 전부 더하고 뺀 값
    @Test
    public void sum_balance_mismatch_test() {

        jdbcTemplate.update("UPDATE LEDGER SET amount = 1000 WHERE type = 'DEPOSIT' AND account_id = ?", accountA.getId());

        ReconciliationResult reconciliationResult = reconciliationService.reconcile();
        assertEquals(0L, reconciliationResult.getTransferMismatches().size());
        assertEquals(0L, reconciliationResult.getLastBalanceMismatches().size());
        assertEquals(1L, reconciliationResult.getSumBalanceMismatches().size());

        assertEquals(-29000L, reconciliationResult.getSumBalanceMismatches().get(0).getLedgerBalance());

    }
}
