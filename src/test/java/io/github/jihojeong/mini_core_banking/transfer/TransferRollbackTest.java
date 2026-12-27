package io.github.jihojeong.mini_core_banking.transfer;

import io.github.jihojeong.mini_core_banking.account.Account;
import io.github.jihojeong.mini_core_banking.account.AccountMapper;
import io.github.jihojeong.mini_core_banking.account.AccountService;
import io.github.jihojeong.mini_core_banking.account.DepositWithdrawService;
import io.github.jihojeong.mini_core_banking.ledger.Ledger;
import io.github.jihojeong.mini_core_banking.ledger.LedgerMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class TransferRollbackTest {

    @Autowired
    JdbcTemplate jdbcTemplate;

    Account accountA;
    Account accountB;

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
        jdbcTemplate.update("DELETE from ledger");
        jdbcTemplate.update("DELETE from account");

        accountA = accountService.open("클로드");
        accountB = accountService.open("지호");

        depositWithdrawService.depositService(accountA.getAccountNumber(), 100000L);
        depositWithdrawService.depositService(accountB.getAccountNumber(), 50000L);

        assertEquals(100000L, accountMapper.findById(accountA.getId()).getBalance());
        assertEquals(50000L, accountMapper.findById(accountB.getId()).getBalance());

    }

    @Test
    public void sender_ledger_rollback_test() {

        Account sender, receiver;
        Ledger senderLedger = new Ledger();
        Long number;

        int beforeSize, afterSize;

        List<Ledger> ledgerA, ledgerB;
        ledgerA = ledgerMapper.findByAccountId(accountA.getId(), null);
        ledgerB = ledgerMapper.findByAccountId(accountB.getId(), null);

        beforeSize = ledgerA.size() + ledgerB.size();

        assertEquals(2, beforeSize);

        number = ledgerMapper.nextTransactionNoSeq();
        //출금 원장을 미리 작성 해서 출금때 롤백 확인
        senderLedger.setAccountId(accountA.getId());
        senderLedger.setTransactionNo(number + 1);
        senderLedger.setType("TRANSFER_OUT");
        senderLedger.setAmount(10000L);
        senderLedger.setBalanceAfter(90000L);
        senderLedger.setCounterpartyAccountId(accountB.getId());

        ledgerMapper.insert(senderLedger);

        assertThrows(
                DuplicateKeyException.class, () ->
                transferService.transferService(accountA.getAccountNumber(), accountB.getAccountNumber(), 10000L, UUID.randomUUID().toString())
        );

        sender = accountMapper.findById(accountA.getId());
        receiver = accountMapper.findById(accountB.getId());

        ledgerA = ledgerMapper.findByAccountId(accountA.getId(), null);
        ledgerB = ledgerMapper.findByAccountId(accountB.getId(), null);

        afterSize = ledgerA.size() + ledgerB.size();

        assertEquals(number + 2, ledgerMapper.nextTransactionNoSeq());
        assertEquals(100000L,sender.getBalance());
        assertEquals(50000L,receiver.getBalance());
        assertEquals(3,afterSize);
    }

    @Test
    public void receiver_ledger_rollback_test() {

        Account sender, receiver;
        Ledger receiverLedger = new Ledger();
        Long number;

        int beforeSize, afterSize;

        List<Ledger> ledgerA, ledgerB;
        ledgerA = ledgerMapper.findByAccountId(accountA.getId(), null);
        ledgerB = ledgerMapper.findByAccountId(accountB.getId(), null);

        beforeSize = ledgerA.size() + ledgerB.size();

        assertEquals(2, beforeSize);

        number = ledgerMapper.nextTransactionNoSeq();
        //입금 원장을 미리 작성 해서 입금때 롤백 확인
        receiverLedger.setAccountId(accountB.getId());
        receiverLedger.setTransactionNo(number + 1);
        receiverLedger.setType("TRANSFER_IN");
        receiverLedger.setAmount(10000L);
        receiverLedger.setBalanceAfter(60000L);
        receiverLedger.setCounterpartyAccountId(accountA.getId());

        ledgerMapper.insert(receiverLedger);

        assertThrows(
                DuplicateKeyException.class, () ->
                        transferService.transferService(accountA.getAccountNumber(), accountB.getAccountNumber(), 10000L, UUID.randomUUID().toString())
        );

        sender = accountMapper.findById(accountA.getId());
        receiver = accountMapper.findById(accountB.getId());

        ledgerA = ledgerMapper.findByAccountId(accountA.getId(), null);
        ledgerB = ledgerMapper.findByAccountId(accountB.getId(), null);

        afterSize = ledgerA.size() + ledgerB.size();

        assertEquals(number + 2, ledgerMapper.nextTransactionNoSeq());
        assertEquals(100000L,sender.getBalance());
        assertEquals(50000L,receiver.getBalance());
        assertEquals(3,afterSize);

    }

}
