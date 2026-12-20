package io.github.jihojeong.mini_core_banking.transfer;

import io.github.jihojeong.mini_core_banking.account.Account;
import io.github.jihojeong.mini_core_banking.account.AccountMapper;
import io.github.jihojeong.mini_core_banking.account.AccountService;
import io.github.jihojeong.mini_core_banking.account.DepositWithdrawService;
import io.github.jihojeong.mini_core_banking.ledger.LedgerMapper;
import io.github.jihojeong.mini_core_banking.ledger.Ledger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class TransferServiceTest {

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
    public void transfer_test() {

        TransferLedger transferLedger;
        Ledger senderLedger, receiverLedger;
        List<Ledger> senderResult, receiverResult;

        //A -> B 30000 이체
        transferLedger = transferService.transferService(accountA.getAccountNumber(), accountB.getAccountNumber(), 30000L);

        //잔액
        assertEquals(70000L, accountMapper.findById(accountA.getId()).getBalance());
        assertEquals(80000L, accountMapper.findById(accountB.getId()).getBalance());

        //반환된 원장
        senderLedger = transferLedger.getSender();
        receiverLedger = transferLedger.getReceiver();

        assertEquals(senderLedger.getTransactionNo(), receiverLedger.getTransactionNo());
        assertEquals("TRANSFER_OUT", senderLedger.getType());
        assertEquals("TRANSFER_IN", receiverLedger.getType());

        //DB에서 읽은 원장
        senderResult = ledgerMapper.findByAccountId(accountA.getId(), "TRANSFER_OUT");
        receiverResult = ledgerMapper.findByAccountId(accountB.getId(), "TRANSFER_IN");

        assertEquals(1, senderResult.size());
        assertEquals(30000L, senderResult.get(0).getAmount());
        assertEquals(70000L, senderResult.get(0).getBalanceAfter());
        assertEquals(accountB.getId(), senderResult.get(0).getCounterpartyAccountId());

        assertEquals(1, receiverResult.size());
        assertEquals(30000L, receiverResult.get(0).getAmount());
        assertEquals(80000L, receiverResult.get(0).getBalanceAfter());
        assertEquals(accountA.getId(), receiverResult.get(0).getCounterpartyAccountId());
    }

}
