package io.github.jihojeong.mini_core_banking.account;

import io.github.jihojeong.mini_core_banking.ledger.Ledger;
import io.github.jihojeong.mini_core_banking.ledger.LedgerMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class DepositWithdrawRollbackTest {

    @Autowired
    JdbcTemplate jdbcTemplate;

    Account accountA;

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


    @BeforeEach
    public void setUp() {

        //테이블 데이터 삭제
        jdbcTemplate.update("DELETE from ledger");
        jdbcTemplate.update("DELETE from account");

        accountA = accountService.open("클로드");

        Account afterA;

        depositWithdrawService.depositService(accountA.getAccountNumber(),100000L);
        afterA = accountMapper.findById(accountA.getId());
        assertEquals(100000L, afterA.getBalance());
    }

    //잔액·원장 롤백 테스트
    @Test
    public void ledger_rollback_test() {

        List<Ledger> result;
        Ledger testLedger = new Ledger();
        Long number;
        result = ledgerMapper.findByAccountId(accountA.getId(),null);
        number = result.get(0).getTransactionNo();

        testLedger.setAccountId(accountA.getId());
        testLedger.setTransactionNo(number + 1);
        testLedger.setType("DEPOSIT");
        testLedger.setAmount(1000L);
        testLedger.setBalanceAfter(1000L);
        testLedger.setCounterpartyAccountId(null);

        ledgerMapper.insert(testLedger);

        assertThrows(
                DuplicateKeyException.class, () // 10만원 입금 실패
                        ->depositWithdrawService.depositService(accountA.getAccountNumber(),100000L)
        );
        Account failDeposit = accountMapper.findById(accountA.getId());
        assertEquals(100000L, failDeposit.getBalance());

    }

}
