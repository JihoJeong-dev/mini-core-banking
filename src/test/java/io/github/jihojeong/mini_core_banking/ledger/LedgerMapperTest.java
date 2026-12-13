package io.github.jihojeong.mini_core_banking.ledger;

import io.github.jihojeong.mini_core_banking.account.Account;
import io.github.jihojeong.mini_core_banking.account.AccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;


@SpringBootTest
@Transactional
public class LedgerMapperTest {

    @Autowired LedgerMapper ledgerMapper;
    @Autowired
    AccountService accountService; //원장 조회를 위해 계좌 개설 서비스 추가

    Account accountA;// 테스트 계좌 A
    Account accountB;// 테스트 계좌 B

    @BeforeEach
    void setUp() {
        accountA = accountService.open("정지호");
        accountB = accountService.open("클로드");
    }

    @Test
    public void insert_deposit_and_find(){

        Long transactionNo = ledgerMapper.nextTransactionNoSeq();

        Ledger ledgerTest = new Ledger();
        ledgerTest.setAccountId(accountA.getId());
        ledgerTest.setAmount(1000L);
        ledgerTest.setBalanceAfter(1000L);
        ledgerTest.setTransactionNo(transactionNo);   // 반환값을 넣도록 변경
        ledgerTest.setCounterpartyAccountId(null);
        ledgerTest.setType("DEPOSIT");


        // When
        ledgerMapper.insert(ledgerTest);
        List<Ledger> result = ledgerMapper.findByAccountId(accountA.getId(), "DEPOSIT");


        assertEquals(1, result.size());
        Ledger found = result.get(0);
        assertEquals(transactionNo, found.getTransactionNo());
        assertEquals(accountA.getId(), found.getAccountId());
        assertEquals("DEPOSIT", found.getType());
        assertEquals(1000L, found.getAmount());
        assertEquals(1000L, found.getBalanceAfter());
        assertNull(found.getCounterpartyAccountId());
        assertNotNull(found.getCreatedAt());

        System.out.println("===== 계좌 A =====");
        System.out.println(accountA.getId() + " / " + accountA.getAccountNumber() + " / "
                + accountA.getOwnerName() + " / " + accountA.getBalance() + " / " + accountA.getStatus());

        System.out.println("===== 계좌 B =====");
        System.out.println(accountB.getId() + " / " + accountB.getAccountNumber() + " / "
                + accountB.getOwnerName() + " / " + accountB.getBalance() + " / " + accountB.getStatus());

        System.out.println("===== 원장 =====");
        for (Ledger l : result) {
            System.out.println(l.getId() + " / " + l.getTransactionNo() + " / " + l.getAccountId()
                    + " / " + l.getType() + " / " + l.getAmount() + " / " + l.getBalanceAfter()
                    + " / " + l.getCounterpartyAccountId() + " / " + l.getCreatedAt());
        }

    }

    @Test
    public void next_transaction_no_increases() {
        Long firstValue = ledgerMapper.nextTransactionNoSeq();
        Long secondValue = ledgerMapper.nextTransactionNoSeq();

        System.out.println(firstValue);
        System.out.println(secondValue);

        assertTrue(firstValue < secondValue);
    }

    @Test
    public void find_by_account_id_and_type(){

        Long transactionNo;

        Ledger testValue_1 = createLedger("DEPOSIT", 1000L,1000L, null);
        Ledger testValue_2 = createLedger("DEPOSIT", 1000L,2000L, null);
        Ledger testValue_3 = createLedger("WITHDRAW", 2000L,0L, null);

        transactionNo = testValue_1.getTransactionNo();

        // When
        ledgerMapper.insert(testValue_1);
        ledgerMapper.insert(testValue_2);
        ledgerMapper.insert(testValue_3);
        List<Ledger> result = ledgerMapper.findByAccountId(accountA.getId(), "DEPOSIT");


        assertEquals(2, result.size());
        Ledger found = result.get(0);
        assertEquals(transactionNo, found.getTransactionNo());
        assertEquals(accountA.getId(), found.getAccountId());
        assertEquals("DEPOSIT", found.getType());
        assertEquals(1000L, found.getAmount());
        assertEquals(1000L, found.getBalanceAfter());
        assertNull(found.getCounterpartyAccountId());
        assertNotNull(found.getCreatedAt());

        System.out.println("===== 계좌 A =====");
        System.out.println(accountA.getId() + " / " + accountA.getAccountNumber() + " / "
                + accountA.getOwnerName() + " / " + accountA.getBalance() + " / " + accountA.getStatus());

        System.out.println("===== 계좌 B =====");
        System.out.println(accountB.getId() + " / " + accountB.getAccountNumber() + " / "
                + accountB.getOwnerName() + " / " + accountB.getBalance() + " / " + accountB.getStatus());

        System.out.println("===== 원장 =====");
        for (Ledger l : result) {
            System.out.println(l.getId() + " / " + l.getTransactionNo() + " / " + l.getAccountId()
                    + " / " + l.getType() + " / " + l.getAmount() + " / " + l.getBalanceAfter()
                    + " / " + l.getCounterpartyAccountId() + " / " + l.getCreatedAt());
        }
    }

    @Test
    public void find_by_account_id_without_type() {

        Ledger firstDepositValue = createLedger("DEPOSIT", 1000L,1000L, null);
        Ledger secondDepositValue = createLedger("DEPOSIT", 1000L,2000L, null);
        Ledger firstWithdrawValue = createLedger("WITHDRAW", 2000L,0L, null);
        Ledger firstTransferInValue = createLedger("TRANSFER_IN", 2000L,2000L, accountB.getId());

        ledgerMapper.insert(firstDepositValue);
        ledgerMapper.insert(secondDepositValue);
        ledgerMapper.insert(firstWithdrawValue);
        ledgerMapper.insert(firstTransferInValue);


        List<Ledger> result = ledgerMapper.findByAccountId(accountA.getId(),null);

        assertEquals(4, result.size());

        System.out.println("===== 계좌 A =====");
        System.out.println(accountA.getId() + " / " + accountA.getAccountNumber() + " / "
                + accountA.getOwnerName() + " / " + accountA.getBalance() + " / " + accountA.getStatus());

        System.out.println("===== 계좌 B =====");
        System.out.println(accountB.getId() + " / " + accountB.getAccountNumber() + " / "
                + accountB.getOwnerName() + " / " + accountB.getBalance() + " / " + accountB.getStatus());

        System.out.println("===== 원장 =====");
        for (Ledger l : result) {
            System.out.println(l.getId() + " / " + l.getTransactionNo() + " / " + l.getAccountId()
                    + " / " + l.getType() + " / " + l.getAmount() + " / " + l.getBalanceAfter()
                    + " / " + l.getCounterpartyAccountId() + " / " + l.getCreatedAt());
        }

    }

    @Test
    public void unique_transaction_no_and_account_id() {

        Ledger firstDepositValue = createLedger("DEPOSIT", 1000L,1000L, null);
        Ledger secondDepositValue = createLedger("DEPOSIT", 1000L,2000L, null);

        secondDepositValue.setTransactionNo(firstDepositValue.getTransactionNo());

        ledgerMapper.insert(firstDepositValue);
        assertThrows(
                DuplicateKeyException.class, //UNIQUE나 PK 제약을 어겼을 때 나오는 오류가 뜨면 통과
                () -> ledgerMapper.insert(secondDepositValue)
        );
    }

    @Test
    public void same_transaction_no_different_account() {

        Ledger firstDepositValue = createLedger("DEPOSIT", 1000L,1000L, null);
        Ledger secondDepositValue = createLedger("DEPOSIT", 1000L,2000L, null);

        secondDepositValue.setTransactionNo(firstDepositValue.getTransactionNo());
        secondDepositValue.setAccountId(accountB.getId());

        ledgerMapper.insert(firstDepositValue);
        assertDoesNotThrow(() -> ledgerMapper.insert(secondDepositValue));
    }

    @Test
    public void amount_check() {

        Ledger firstDepositValue = createLedger("DEPOSIT", 0L,1000L, null);

        assertThrows(DataIntegrityViolationException.class, () -> ledgerMapper.insert(firstDepositValue));
        firstDepositValue.setAmount(-1000L);
        assertThrows(DataIntegrityViolationException.class, () -> ledgerMapper.insert(firstDepositValue));
        //데이터 무결성 제약 위반 (DB 조건에 0 초과로 걸어놨기 때문에)

    }


    private Ledger createLedger(String type, long amount, long balanceAfter, Long counterpartyAccountId) {
        Ledger ledger = new Ledger();
        ledger.setAccountId(accountA.getId());
        ledger.setTransactionNo(ledgerMapper.nextTransactionNoSeq());
        ledger.setType(type);
        ledger.setAmount(amount);
        ledger.setBalanceAfter(balanceAfter);
        ledger.setCounterpartyAccountId(counterpartyAccountId);
        return ledger;
    }
}
