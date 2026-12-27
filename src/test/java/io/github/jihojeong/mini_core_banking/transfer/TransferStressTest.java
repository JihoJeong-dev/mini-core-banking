package io.github.jihojeong.mini_core_banking.transfer;

import io.github.jihojeong.mini_core_banking.account.Account;
import io.github.jihojeong.mini_core_banking.account.AccountService;
import io.github.jihojeong.mini_core_banking.account.DepositWithdrawService;
import io.github.jihojeong.mini_core_banking.account.InsufficientBalanceException;
import io.github.jihojeong.mini_core_banking.reconciliation.ReconciliationResult;
import io.github.jihojeong.mini_core_banking.reconciliation.ReconciliationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class TransferStressTest {

    static final int ACCOUNT_COUNT = 10;
    static final int TRANSFER_COUNT = 10000;
    static final int THREAD_COUNT = 20;

    @Autowired
    JdbcTemplate jdbcTemplate;

    List<Account> accounts;

    //Service
    @Autowired
    AccountService accountService;
    @Autowired
    DepositWithdrawService depositWithdrawService;
    @Autowired
    TransferService transferService;

    @Autowired
    ReconciliationService reconciliationService;


    @BeforeEach
    public void setUp() {

        //테이블 데이터 삭제
        jdbcTemplate.update("DELETE from transfer_idempotency");
        jdbcTemplate.update("DELETE from ledger");
        jdbcTemplate.update("DELETE from account");

        accounts = new ArrayList<>();

        for (int i = 0; i < ACCOUNT_COUNT; i++) {
            Account account = accountService.open("계좌" + i);
            depositWithdrawService.depositService(account.getAccountNumber(), 100000L);
            accounts.add(account);
        }
    }

    //랜덤 이체 만 건
    @Test
    public void transfer_stress_test() {
        ConcurrentLinkedQueue<Exception> errorList = new ConcurrentLinkedQueue<>();// 에러 리스트
        ExecutorService banking = Executors.newFixedThreadPool(THREAD_COUNT);
        CountDownLatch done = new CountDownLatch(TRANSFER_COUNT);
        AtomicInteger finishedBanking = new AtomicInteger();
        AtomicInteger insufficientBalance = new AtomicInteger();
        ReconciliationResult reconciliationResult;

        long startTime = System.currentTimeMillis();

        for (int i = 0; i < TRANSFER_COUNT; i++) {

            //테스트 변수
            List<Account> bankAccounts = pickTwoAccounts();
            String idempotencyKey = UUID.randomUUID().toString();
            Long randomAmount = ThreadLocalRandom.current().nextLong(1000L, 10001L);


            banking.submit(() -> {
                try {
                    transferService.transferService(bankAccounts.get(0).getAccountNumber(),bankAccounts.get(1).getAccountNumber(),randomAmount,idempotencyKey);
                    finishedBanking.incrementAndGet();
                } catch (InsufficientBalanceException e) {
                    insufficientBalance.incrementAndGet();
                } catch (RuntimeException e) {
                    errorList.add(e);
                }
                finally {
                    done.countDown();
                }
            });
        }

        try {
            boolean finished = done.await(5, TimeUnit.MINUTES);   // 다 끝날 때까지 최대 5분
            assertTrue(finished);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        finally {
            banking.shutdown();
        }

        double seconds = (System.currentTimeMillis() - startTime) / 1000.0;

        //결과 출력
        System.out.println("성공 " + finishedBanking.get() + "건");
        System.out.println("잔액 부족 " + insufficientBalance.get() + "건");
        System.out.println("에러 " + errorList.size() + "건");
        System.out.println("걸린 시간 " + seconds + "초, 초당 " + Math.round(TRANSFER_COUNT / seconds) + "건");
        for (Exception e : errorList) {
            System.out.println(e);
        }

        assertEquals(TRANSFER_COUNT, finishedBanking.get() + errorList.size() + insufficientBalance.get());
        assertEquals(0, errorList.size());
        reconciliationResult = reconciliationService.reconcile();
        assertTrue(reconciliationResult.isMatched());
        

    }



    //서로 다른 계좌 2개 뽑기 (0번: 보내는 계좌, 1번: 받는 계좌)
    private List<Account> pickTwoAccounts() {

        int sender = ThreadLocalRandom.current().nextInt(accounts.size());
        int receiver = ThreadLocalRandom.current().nextInt(accounts.size());

        //같은 계좌면 다시 뽑기
        while (sender == receiver) {
            receiver = ThreadLocalRandom.current().nextInt(accounts.size());
        }

        return List.of(accounts.get(sender), accounts.get(receiver));
    }
}
