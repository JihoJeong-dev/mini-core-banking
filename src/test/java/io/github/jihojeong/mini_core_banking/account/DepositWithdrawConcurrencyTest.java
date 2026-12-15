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
import java.util.concurrent.atomic.AtomicLong;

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

        //에러를 저장할 큐 , + 성공개수의 역산으로 사용
        ConcurrentLinkedQueue<RuntimeException> errorList = new ConcurrentLinkedQueue<>();

        //출금 성공한 것들의 값만 저장
        AtomicLong amounts = new AtomicLong();

        //출금 스레드
        List<Thread> withDraw = new ArrayList<>();

        //스레드 동기화를 위한 Latch 변수
        CountDownLatch ready = new CountDownLatch(10);
        CountDownLatch mainStart = new CountDownLatch(10);


        for (int i = 0; i < 10; i++) {
            withDraw.add(new Thread(() -> {
                ready.countDown();
                try {
                    //스레드를 한번에 실행시키기 위해 await을 건다.
                    ready.await();
                    depositWithdrawService.withdrawService(accountA.getAccountNumber(),16500L);
                    amounts.addAndGet(16500L);

                }catch (RuntimeException e) {
                    // 출금 실패 기록
                    errorList.add(e);
                }
                catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
                finally {
                    //스레드가 종료 되기전 메인latch 변수를 1씩 줄여가며 출금 스레드가 끝났다는걸 알림
                    mainStart.countDown();
                }

            }));
        }
        //스레드 시작
        for (Thread thread : withDraw) {
            thread.start();
        }
        try {
            //메인 스레드가 먼저 종료 되지 않기위해 await를 시킴 다른 스레드가종료 된 후 종료 되게 하기위해서
            mainStart.await();
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }

        assertEquals(4,errorList.size());
        for(RuntimeException dist : errorList) {
            assertInstanceOf(InsufficientBalanceException.class, dist);
        }

        Account resultAccountA = accountMapper.findById(accountA.getId());

        List<Ledger> resultLedger = ledgerMapper.findByAccountId(accountA.getId(), null);
        assertEquals(resultAccountA.getBalance(), resultLedger.get(resultLedger.size() - 1).getBalanceAfter());
        assertEquals(100000L - amounts.get(),  resultAccountA.getBalance());
        assertEquals(7, resultLedger.size());
    }

    @Override
    public void run() {
        System.out.println("입/출금 스레드 시작");
    }
}
