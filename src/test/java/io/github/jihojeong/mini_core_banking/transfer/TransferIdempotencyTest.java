package io.github.jihojeong.mini_core_banking.transfer;

import io.github.jihojeong.mini_core_banking.account.*;
import io.github.jihojeong.mini_core_banking.ledger.LedgerMapper;
import io.github.jihojeong.mini_core_banking.ledger.Ledger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class TransferIdempotencyTest {

    @Autowired
    JdbcTemplate jdbcTemplate;

    Account accountA;
    Account accountB;
    Account accountC;

    //Mapper
    @Autowired
    AccountMapper accountMapper;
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
        jdbcTemplate.update("DELETE from transfer_idempotency");
        jdbcTemplate.update("DELETE from ledger");
        jdbcTemplate.update("DELETE from account");

        accountA = accountService.open("클로드");
        accountB = accountService.open("지호");
        accountC = accountService.open("브라우니");

        depositWithdrawService.depositService(accountA.getAccountNumber(), 100000L);
        depositWithdrawService.depositService(accountB.getAccountNumber(), 50000L);

        assertEquals(100000L, accountMapper.findById(accountA.getId()).getBalance());
        assertEquals(50000L, accountMapper.findById(accountB.getId()).getBalance());
    }

    //같은 키로 다시 보내기
    @Test
    public void same_key_transfer_test() {
        String idempotencyKey = UUID.randomUUID().toString();

        Account afterService;

        TransferLedger firstTransferLedger, secondTransferLedger;

        firstTransferLedger = transferService.transferService(accountA.getAccountNumber(),accountB.getAccountNumber(), 20000L,idempotencyKey);

        secondTransferLedger = transferService.transferService(accountA.getAccountNumber(),accountB.getAccountNumber(), 20000L,idempotencyKey);

        afterService = accountMapper.findByAccountNumber(accountA.getAccountNumber());

        assertEquals(firstTransferLedger.getSenderLedger().getTransactionNo(), secondTransferLedger.getSenderLedger().getTransactionNo());
        assertEquals(firstTransferLedger.getReceiverLedger().getTransactionNo(), secondTransferLedger.getReceiverLedger().getTransactionNo());

        assertEquals(80000L, accountMapper.findById(afterService.getId()).getBalance());
        assertEquals(accountA.getId(), secondTransferLedger.getSenderLedger().getAccountId());
        assertEquals(accountB.getId(), secondTransferLedger.getReceiverLedger().getAccountId());

    }

    //처음 이체 후 잔액이 부족해진 상태에서 같은 키
    @Test
    public void same_key_insufficient_balance_test() {
        String idempotencyKey = UUID.randomUUID().toString();

        TransferLedger transferLedger;

        transferService.transferService(accountA.getAccountNumber(),accountB.getAccountNumber(), 100000L,idempotencyKey);


        transferLedger = transferService.transferService(accountA.getAccountNumber(),accountB.getAccountNumber(), 100000L,idempotencyKey);

        assertEquals(accountA.getId(), transferLedger.getSenderLedger().getAccountId());
        assertEquals(accountB.getId(), transferLedger.getReceiverLedger().getAccountId());




    }

    //처음 이체 후 계좌가 정지된 상태에서 같은 키
    @Test
    public void same_key_no_active_status_test() {

        String idempotencyKey = UUID.randomUUID().toString();

        TransferLedger transferLedger;

        transferService.transferService(accountA.getAccountNumber(),accountB.getAccountNumber(), 20000L,idempotencyKey);

        accountMapper.updateStatus(accountA.getId(),"SUSPENDED");

        transferLedger = transferService.transferService(accountA.getAccountNumber(),accountB.getAccountNumber(), 20000L,idempotencyKey);
        assertEquals(accountA.getId(), transferLedger.getSenderLedger().getAccountId());
        assertEquals(accountB.getId(), transferLedger.getReceiverLedger().getAccountId());

    }

    //멱등키 null
    @Test
    public void null_key_transfer_test() {

        assertThrows(IllegalArgumentException.class, () -> {
            transferService.transferService(accountA.getAccountNumber(),accountB.getAccountNumber(), 20000L,null);
        });
    }

    //같은 키, 다른 내용
    @Test
    public void same_key_different_request_test() {
        String idempotencyKey = UUID.randomUUID().toString();

        Account afterService;

        transferService.transferService(accountA.getAccountNumber(),accountB.getAccountNumber(), 20000L,idempotencyKey);

        assertThrows(IllegalArgumentException.class, () -> {
            transferService.transferService(accountA.getAccountNumber(),accountB.getAccountNumber(), 50000L,idempotencyKey);
        });

        assertThrows(IllegalArgumentException.class, () -> {
            transferService.transferService(accountC.getAccountNumber(),accountB.getAccountNumber(), 20000L,idempotencyKey);
        });

        assertThrows(IllegalArgumentException.class, () -> {
            transferService.transferService(accountA.getAccountNumber(),accountC.getAccountNumber(), 20000L,idempotencyKey);
        });

        afterService = accountMapper.findByAccountNumber(accountA.getAccountNumber());

        assertEquals(80000L, accountMapper.findById(afterService.getId()).getBalance());

    }
}
