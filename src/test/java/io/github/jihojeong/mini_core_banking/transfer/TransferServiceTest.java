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
        transferLedger = transferService.transferService(accountA.getAccountNumber(), accountB.getAccountNumber(), 30000L, UUID.randomUUID().toString());

        //잔액
        assertEquals(70000L, accountMapper.findById(accountA.getId()).getBalance());
        assertEquals(80000L, accountMapper.findById(accountB.getId()).getBalance());

        //반환된 원장
        senderLedger = transferLedger.getSenderLedger();
        receiverLedger = transferLedger.getReceiverLedger();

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

    @Test
    public void invalid_amount_transfer_test() {

        Account senderAccount, receiverAccount;
        List<Ledger> senderResult, receiverResult;

        //금액 0, 음수, null 입력
        assertThrows(IllegalArgumentException.class, () ->
                transferService.transferService(accountA.getAccountNumber(), accountB.getAccountNumber(), 0L, UUID.randomUUID().toString())
        );

        assertThrows(IllegalArgumentException.class, () ->
                transferService.transferService(accountA.getAccountNumber(), accountB.getAccountNumber(), -1000L, UUID.randomUUID().toString())
        );

        assertThrows(IllegalArgumentException.class, () ->
                transferService.transferService(accountA.getAccountNumber(), accountB.getAccountNumber(), null, UUID.randomUUID().toString())
        );

        senderAccount = accountMapper.findById(accountA.getId());
        assertEquals(100000L, senderAccount.getBalance());

        receiverAccount = accountMapper.findById(accountB.getId());
        assertEquals(50000L, receiverAccount.getBalance());

        senderResult = ledgerMapper.findByAccountId(accountA.getId(),"TRANSFER_OUT");
        assertEquals(0, senderResult.size());

        receiverResult = ledgerMapper.findByAccountId(accountB.getId(),"TRANSFER_IN");
        assertEquals(0, receiverResult.size());

    }

    @Test
    public void insufficient_balance_transfer_test() {

        Account senderAccount, receiverAccount;
        List<Ledger> senderResult, receiverResult;

        //A계좌 잔액부족
        assertThrows(InsufficientBalanceException.class, () ->
                transferService.transferService(accountA.getAccountNumber(), accountB.getAccountNumber(), 110000L, UUID.randomUUID().toString())
        );

        senderAccount = accountMapper.findById(accountA.getId());
        assertEquals(100000L, senderAccount.getBalance());

        receiverAccount = accountMapper.findById(accountB.getId());
        assertEquals(50000L, receiverAccount.getBalance());

        senderResult = ledgerMapper.findByAccountId(accountA.getId(),"TRANSFER_OUT");
        assertEquals(0, senderResult.size());

        receiverResult = ledgerMapper.findByAccountId(accountB.getId(),"TRANSFER_IN");
        assertEquals(0, receiverResult.size());

    }

    @Test
    public void invalid_account_transfer_test() {

        Account senderAccount, receiverAccount;
        List<Ledger> senderResult, receiverResult;

        //존재하지 않는 출금 계좌
        assertThrows(IllegalArgumentException.class, () ->
                transferService.transferService("000000-00-000000", accountB.getAccountNumber(), 10000L, UUID.randomUUID().toString())
        );
        //존재하지 않는 입금 계좌
        assertThrows(IllegalArgumentException.class, () ->
                transferService.transferService(accountA.getAccountNumber(), "000000-00-000000", 10000L, UUID.randomUUID().toString())
        );
        //출금계좌에 null 값
        assertThrows(IllegalArgumentException.class, () ->
                transferService.transferService(null, accountB.getAccountNumber(), 10000L, UUID.randomUUID().toString())
        );
        //입금계좌에 null 값
        assertThrows(IllegalArgumentException.class, () ->
                transferService.transferService(accountA.getAccountNumber(), null, 10000L, UUID.randomUUID().toString())
        );
        //자신의 계좌로 이체
        assertThrows(IllegalArgumentException.class, () ->
                transferService.transferService(accountA.getAccountNumber(), accountA.getAccountNumber(), 10000L, UUID.randomUUID().toString())
        );

        senderAccount = accountMapper.findById(accountA.getId());
        assertEquals(100000L, senderAccount.getBalance());

        receiverAccount = accountMapper.findById(accountB.getId());
        assertEquals(50000L, receiverAccount.getBalance());

        senderResult = ledgerMapper.findByAccountId(accountA.getId(),"TRANSFER_OUT");
        assertEquals(0, senderResult.size());

        receiverResult = ledgerMapper.findByAccountId(accountB.getId(),"TRANSFER_IN");
        assertEquals(0, receiverResult.size());

    }

    @Test
    public void no_active_status_transfer_test() {

        Account senderAccount, receiverAccount;
        List<Ledger> senderResult, receiverResult;

        //DB에서 accountA 정보 받아오기
        senderAccount =  accountMapper.findById(accountA.getId());

        //계좌 상태에 따른 입금 처리 테스트를 위한 출금계좌(A) 상태 변경
        assertEquals("ACTIVE",senderAccount.getStatus());
        accountMapper.updateStatus(senderAccount.getId(),"SUSPENDED");

        senderAccount =  accountMapper.findById(accountA.getId());
        assertEquals("SUSPENDED",senderAccount.getStatus());
        //출금 계좌가 거래정지
        assertThrows(
                IllegalStateException.class, () ->
                transferService.transferService(accountA.getAccountNumber(), accountB.getAccountNumber(), 10000L, UUID.randomUUID().toString())
        );
        accountMapper.updateStatus(senderAccount.getId(),"CLOSED");
        senderAccount =  accountMapper.findById(accountA.getId());
        assertEquals("CLOSED",senderAccount.getStatus());
        //출금 계좌가 해지된 계좌
        assertThrows(
                IllegalStateException.class, () ->
                transferService.transferService(accountA.getAccountNumber(), accountB.getAccountNumber(), 10000L, UUID.randomUUID().toString())
        );

        //입금 계좌의 상태를 확인하기위해 상태변경
        accountMapper.updateStatus(senderAccount.getId(),"ACTIVE");
        senderAccount =  accountMapper.findById(accountA.getId());
        assertEquals("ACTIVE",senderAccount.getStatus());
        //입금계좌(B)의 상태를 변경
        accountMapper.updateStatus(accountB.getId(),"SUSPENDED");
        receiverAccount =  accountMapper.findById(accountB.getId());
        assertEquals("SUSPENDED",receiverAccount.getStatus());
        //입금 계좌가 거래정지
        assertThrows(
                IllegalStateException.class, () ->
                transferService.transferService(accountA.getAccountNumber(), accountB.getAccountNumber(), 10000L, UUID.randomUUID().toString())
        );
        accountMapper.updateStatus(accountB.getId(),"CLOSED");
        receiverAccount = accountMapper.findById(accountB.getId());
        assertEquals("CLOSED",receiverAccount.getStatus());
        //입금 계좌가 해지된 계좌
        assertThrows(
                IllegalStateException.class, () ->
                transferService.transferService(accountA.getAccountNumber(), accountB.getAccountNumber(), 10000L, UUID.randomUUID().toString())
        );

        senderAccount = accountMapper.findById(accountA.getId());
        assertEquals(100000L, senderAccount.getBalance());

        receiverAccount = accountMapper.findById(accountB.getId());
        assertEquals(50000L, receiverAccount.getBalance());

        senderResult = ledgerMapper.findByAccountId(accountA.getId(),"TRANSFER_OUT");
        assertEquals(0, senderResult.size());

        receiverResult = ledgerMapper.findByAccountId(accountB.getId(),"TRANSFER_IN");
        assertEquals(0, receiverResult.size());

    }

}
