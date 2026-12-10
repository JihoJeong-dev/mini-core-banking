package io.github.jihojeong.mini_core_banking.ledger;

import io.github.jihojeong.mini_core_banking.account.Account;
import io.github.jihojeong.mini_core_banking.account.AccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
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
        List<Ledger> result = ledgerMapper.findByAccountId(accountA.getId(), null);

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
}
