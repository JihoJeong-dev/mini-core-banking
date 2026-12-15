package io.github.jihojeong.mini_core_banking.account;

import io.github.jihojeong.mini_core_banking.ledger.Ledger;
import io.github.jihojeong.mini_core_banking.ledger.LedgerMapper;
import org.assertj.core.api.WithAssertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;


@SpringBootTest
public class DepositWithdrawConcurrencyTest implements Runnable {

    @Autowired
    JdbcTemplate jdbcTemplate;

    Account accountA, accountB;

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
        accountB = accountService.open("정지호");

        Account afterA;

        depositWithdrawService.depositService(accountA.getAccountNumber(),100000L);
        afterA = accountMapper.findById(accountA.getId());
        assertEquals(100000L, afterA.getBalance());


    }

    @Test
    public void concurrent_deposit_test() {

        ConcurrentLinkedQueue<RuntimeException> errorList = new ConcurrentLinkedQueue<>();

        List<Long> amounts = new ArrayList<>();

        List<Thread> deposit = new ArrayList<>();

        CountDownLatch ready = new CountDownLatch(10);
        CountDownLatch start = new CountDownLatch(10);

        for (int i = 0; i < 10; i++) {

            Long value;


            value = ThreadLocalRandom.current().nextLong(1L, 2000L);

            amounts.add(value);
            deposit.add(new Thread(() -> {
                ready.countDown();
                try {
                    ready.await();
                    depositWithdrawService.depositService(accountA.getAccountNumber(),value);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);

                } catch (RuntimeException e) {
                    // 입금 실패 기록
                    errorList.add(e);
                }
                finally {
                    start.countDown();
                }
            }));
        }

        for (Thread thread : deposit) {
            thread.start();
        }
        try {
            start.await();
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        assertTrue(errorList.isEmpty());

        List<Ledger> result = ledgerMapper.findByAccountId(accountA.getId(), null);

        assertEquals(11, result.size());//setup입금 + 입금 스레드 10번

        long sumAmount = amounts.stream().mapToLong(Long::longValue).sum();

        Account finalAccount = accountMapper.findById(accountA.getId());

        assertEquals(100000L + sumAmount, result.get(result.size() - 1).getBalanceAfter());
        assertEquals(result.get(result.size() - 1).getBalanceAfter(), finalAccount.getBalance());







    }

    @Test
    public void concurrent_withdraw_test() {

    }

    @Override
    public void run() {
        System.out.println("입/출금 스레드 시작");

    }
}
