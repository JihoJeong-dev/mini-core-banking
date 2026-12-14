package io.github.jihojeong.mini_core_banking.account;


import io.github.jihojeong.mini_core_banking.ledger.Ledger;
import io.github.jihojeong.mini_core_banking.ledger.LedgerMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Transactional
public class DepositWithdrawServiceTest {

    @Autowired
    DepositWithdrawService depositWithdrawService;
    @Autowired
    AccountMapper accountMapper;
    @Autowired
    LedgerMapper ledgerMapper;
    @Autowired
    AccountService accountService;

    Account accountA;

    @BeforeEach
    public void setup_account() {
        accountA = accountService.open("클로드");
    }

    @Test
    public void only_deposit_test() {

        Ledger ledger;
        List<Ledger> result;

        //예시 값 넣기
        Account account = new Account();
        account.setAccountNumber("938002-00-474782");
        account.setOwnerName("정지호");
        account.setBalance(44832L);
        //맵퍼로 insert
        accountMapper.insert(account);

        ledger = depositWithdrawService.depositService(account.getAccountNumber(),5000L);

        Account afterDeposit = accountMapper.findById(account.getId());

        assertEquals("938002-00-474782", afterDeposit.getAccountNumber());
        assertEquals(49832L, afterDeposit.getBalance());

        assertEquals("DEPOSIT", ledger.getType());
        assertNull(ledger.getCounterpartyAccountId());
        assertEquals(account.getId(), ledger.getAccountId());

        result = ledgerMapper.findByAccountId(account.getId(),null);

        assertEquals(1, result.size());
        assertEquals("DEPOSIT", result.get(0).getType());
        assertEquals(5000L, result.get(0).getAmount());
        assertEquals(49832L, result.get(0).getBalanceAfter());


        for (Ledger l : result) {
            System.out.println(l.getId() + " / " + l.getTransactionNo() + " / " + l.getAccountId()
                    + " / " + l.getType() + " / " + l.getAmount() + " / " + l.getBalanceAfter()
                    + " / " + l.getCounterpartyAccountId() + " / " + l.getCreatedAt());
        }

    }

    @Test
    public void two_times_deposit_test() {

        Ledger firstLedger, secondLedger;
        Account firstDeposit, secondDeposit;

        //찻 번째 입금
        firstLedger = depositWithdrawService.depositService(accountA.getAccountNumber(),3000L);
        firstDeposit = accountMapper.findById(firstLedger.getAccountId());

        assertEquals(accountA.getAccountNumber(), firstDeposit.getAccountNumber());
        assertEquals(accountA.getOwnerName(),firstDeposit.getOwnerName());
        assertEquals(3000L, firstDeposit.getBalance());


        assertNull(firstLedger.getCounterpartyAccountId());
        assertEquals("DEPOSIT",firstLedger.getType());
        assertEquals(3000L, firstLedger.getAmount());
        assertEquals(3000L, firstLedger.getBalanceAfter());


        //두 번째 입금
        secondLedger = depositWithdrawService.depositService(firstDeposit.getAccountNumber(),7000L);
        secondDeposit = accountMapper.findById(secondLedger.getAccountId());

        assertEquals(firstDeposit.getAccountNumber(), secondDeposit.getAccountNumber());
        assertEquals("클로드", secondDeposit.getOwnerName());
        assertEquals(10000L, secondDeposit.getBalance());

        assertNull(secondLedger.getCounterpartyAccountId());
        assertEquals("DEPOSIT", secondLedger.getType());
        assertEquals(7000L, secondLedger.getAmount());
        assertEquals(10000L, secondLedger.getBalanceAfter());
        


        assertTrue(firstLedger.getTransactionNo() < secondLedger.getTransactionNo());

        List<Ledger> result;
        result = ledgerMapper.findByAccountId(firstLedger.getAccountId(),null);

        assertEquals(2, result.size());

        // DB에서 읽은 원장 (created_at, id 순)
        assertEquals(3000L, result.get(0).getBalanceAfter());
        assertEquals(10000L, result.get(1).getBalanceAfter());
    }

    @Test
    public void invalid_amount_deposit_test() {

        assertThrows(
                IllegalArgumentException.class, ()
                        -> depositWithdrawService.depositService(accountA.getAccountNumber(), 0L));
        assertThrows(
                IllegalArgumentException.class, ()
                        -> depositWithdrawService.depositService(accountA.getAccountNumber(), -1000L));
        assertThrows(
                IllegalArgumentException.class, ()
                        -> depositWithdrawService.depositService(accountA.getAccountNumber(), null));


    }

    @Test
    public void unknown_account_deposit_test() {
        assertThrows(
                IllegalArgumentException.class, ()
                        -> depositWithdrawService.depositService("000000-00-000000", 1000L));
    }

    @Test
    public void no_active_status_deposit_test() {
        Account updateAccount;

        //SUSPENDED 케이스
        accountMapper.updateStatus(accountA.getId(),"SUSPENDED");
        updateAccount =  accountMapper.findById(accountA.getId());

        assertEquals("SUSPENDED", updateAccount.getStatus());

        assertThrows(
                IllegalStateException.class, ()
            ->depositWithdrawService.depositService(accountA.getAccountNumber(),3000L)
        );

        //CLOSED 케이스
        accountMapper.updateStatus(accountA.getId(),"CLOSED");
        updateAccount =  accountMapper.findById(accountA.getId());

        assertEquals("CLOSED", updateAccount.getStatus());

        assertThrows(
                IllegalStateException.class, ()
                        ->depositWithdrawService.depositService(accountA.getAccountNumber(),3000L)
        );
    }


    @Test
    public void only_withdraw_test() {

        Account updateAccount, updateAccount_2, afterWithdraw, afterTestAccount;


        //입금 세팅
        depositWithdrawService.depositService(accountA.getAccountNumber(),10000L);
        updateAccount = accountMapper.findById(accountA.getId());
        //입금 확인
        assertEquals(10000L, updateAccount.getBalance());

        //계좌 이상
        assertThrows(
                IllegalArgumentException.class, ()
                        -> depositWithdrawService.withdrawService("000000-00-000000",3000L)
        );

        //출금액 음수
        assertThrows(
                IllegalArgumentException.class, ()
                -> depositWithdrawService.withdrawService(updateAccount.getAccountNumber(),-1L)
        );
        //출금액 0
        assertThrows(
                IllegalArgumentException.class, ()
                        -> depositWithdrawService.withdrawService(updateAccount.getAccountNumber(),0L)
        );
        //잔액 부족
        assertThrows(
                IllegalStateException.class, ()
                        -> depositWithdrawService.withdrawService(updateAccount.getAccountNumber(),10001L)
        );
        //경곗값 확인
        depositWithdrawService.withdrawService(updateAccount.getAccountNumber(),10000L);
        updateAccount_2 =  accountMapper.findById(updateAccount.getId());
        assertEquals(0L, updateAccount_2.getBalance());


        //재 입금
        depositWithdrawService.depositService(updateAccount_2.getAccountNumber(),10000L);

        depositWithdrawService.withdrawService(updateAccount_2.getAccountNumber(),3000L);
        afterWithdraw =  accountMapper.findById(updateAccount_2.getId());
        assertEquals(7000L, afterWithdraw.getBalance());

        //원장 확인 id 순)
        List<Ledger> result;
        result = ledgerMapper.findByAccountId(afterWithdraw.getId(),null);

        assertEquals(4, result.size());

        assertEquals("DEPOSIT", result.get(0).getType());
        assertEquals(10000L, result.get(0).getAmount());
        assertEquals(10000L, result.get(0).getBalanceAfter());

        assertEquals("WITHDRAW", result.get(1).getType());
        assertEquals(10000L, result.get(1).getAmount());
        assertEquals(0L, result.get(1).getBalanceAfter());
        assertNull(result.get(1).getCounterpartyAccountId());

        assertEquals("DEPOSIT", result.get(2).getType());
        assertEquals(10000L, result.get(2).getAmount());
        assertEquals(10000L, result.get(2).getBalanceAfter());

        assertEquals("WITHDRAW", result.get(3).getType());
        assertEquals(3000L, result.get(3).getAmount());
        assertEquals(7000L, result.get(3).getBalanceAfter());
        assertNull(result.get(3).getCounterpartyAccountId());
    }

    @Test
    public void no_active_status_withdraw_test() {

        Account afterDeposit, suspendedUpdate, closedUpdate;

        depositWithdrawService.depositService(accountA.getAccountNumber(),10000L);
        afterDeposit = accountMapper.findById(accountA.getId());
        assertEquals(10000L, afterDeposit.getBalance());

        accountMapper.updateStatus(accountA.getId(),"SUSPENDED");
        suspendedUpdate = accountMapper.findById(accountA.getId());
        assertEquals("SUSPENDED", suspendedUpdate.getStatus());

        assertThrows(
                IllegalStateException.class, ()
                        -> depositWithdrawService.withdrawService(suspendedUpdate.getAccountNumber(),10000L)
        );

        accountMapper.updateStatus(accountA.getId(),"CLOSED");
        closedUpdate = accountMapper.findById(accountA.getId());
        assertEquals("CLOSED", closedUpdate.getStatus());

        assertThrows(
                IllegalStateException.class, ()
                        -> depositWithdrawService.withdrawService(closedUpdate.getAccountNumber(),10000L)
        );

    }



}
