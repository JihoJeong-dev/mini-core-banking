package io.github.jihojeong.mini_core_banking.account;

import io.github.jihojeong.mini_core_banking.ledger.Ledger;
import io.github.jihojeong.mini_core_banking.ledger.LedgerMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;


@SpringBootTest
public class DepositWithdrawConcurrencyTest {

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

    //트랜잭션을 코드로 직접 열고 닫는 도구 (락 대기 시간 테스트용)
    @Autowired
    TransactionTemplate transactionTemplate;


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

    @Test
    public void concurrent_deposit_test() {

        ConcurrentLinkedQueue<Exception> errorList = new ConcurrentLinkedQueue<>();

        List<Long> amounts = new ArrayList<>();

        List<Thread> deposit = new ArrayList<>();

        CountDownLatch ready = new CountDownLatch(10);
        CountDownLatch done = new CountDownLatch(10);

        for (int i = 0; i < 10; i++) {

            Long value;


            value = ThreadLocalRandom.current().nextLong(1L, 2000L);

            amounts.add(value);
            deposit.add(new Thread(() -> {
                ready.countDown();
                try {
                    ready.await();
                    depositWithdrawService.depositService(accountA.getAccountNumber(), value);
                } catch (InterruptedException e) {
                    errorList.add(e);
                    // await 중 인터럽트되면 예외가 던져지면서 인터럽트 상태가 지워짐
                    // 멈추라는 요청이 있었다는 걸 남기려고 다시 켜 둠 테스트 스레드에는 errorList로 관리
                    Thread.currentThread().interrupt();
                } catch (RuntimeException e) {
                    // 입금 실패 기록
                    errorList.add(e);
                }
                finally {
                    done.countDown();
                }
            }));
        }

        for (Thread thread : deposit) {
            thread.start();
        }
        try {
            assertTrue(done.await(5, TimeUnit.SECONDS), "5초 안에 모든 스레드가 끝나지 않음");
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
        ConcurrentLinkedQueue<Exception> errorList = new ConcurrentLinkedQueue<>();

        boolean complete;

        //출금 성공한 것들의 값만 저장
        AtomicLong amounts = new AtomicLong();

        //출금 스레드
        List<Thread> withDraw = new ArrayList<>();

        //스레드 동기화를 위한 Latch 변수
        CountDownLatch ready = new CountDownLatch(10);
        CountDownLatch done = new CountDownLatch(10);


        for (int i = 0; i < 10; i++) {
            withDraw.add(new Thread(() -> {
                ready.countDown();
                try {
                    //스레드를 한번에 실행시키기 위해 await을 건다.
                    ready.await();
                    depositWithdrawService.withdrawService(accountA.getAccountNumber(), 16500L);
                    amounts.addAndGet(16500L);

                }catch (RuntimeException e) {
                    // 출금 실패 기록
                    errorList.add(e);
                }
                catch (InterruptedException e) {
                    errorList.add(e);
                    // await 중 인터럽트되면 예외가 던져지면서 인터럽트 상태가 지워짐
                    // 멈추라는 요청이 있었다는 걸 남기려고 다시 켜 둠 테스트 스레드에는 errorList로 관리
                    Thread.currentThread().interrupt();
                }
                finally {
                    //스레드가 종료 되기전 done latch를 1씩 줄여가며 출금 스레드가 끝났다는걸 알림
                    done.countDown();
                }

            }));
        }
        //스레드 시작
        for (Thread thread : withDraw) {
            thread.start();
        }
        try {
            //메인 스레드가 먼저 종료 되지 않기위해 await를 시킴 다른 스레드가종료 된 후 종료 되게 하기위해서
            assertTrue(done.await(5, TimeUnit.SECONDS), "5초 안에 모든 스레드가 끝나지 않음");
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }

        assertEquals(4,errorList.size());
        for(Exception dist : errorList) {
            assertInstanceOf(InsufficientBalanceException.class, dist);
        }

        Account resultAccountA = accountMapper.findById(accountA.getId());

        List<Ledger> resultLedger = ledgerMapper.findByAccountId(accountA.getId(), null);
        assertEquals(resultAccountA.getBalance(), resultLedger.get(resultLedger.size() - 1).getBalanceAfter());
        assertEquals(100000L - amounts.get(),  resultAccountA.getBalance());
        assertEquals(7, resultLedger.size());
    }

    //락을 3초(WAIT 3)보다 오래 쥐고 있으면 출금은 기다리다 포기해야 한다
    @Test
    public void lock_timeout_withdraw_test() {

        //락을 5초 쥐고 있는 동안 출금 시도
        long[] elapsed = new long[1];
        Exception error = withdrawWhileLocked(5000L, elapsed);

        //출금은 락 대기 시간 초과 예외로 실패해야 함
        assertNotNull(error, "락이 걸려 있는데 출금이 성공함");
        assertInstanceOf(PessimisticLockingFailureException.class, error, "예상과 다른 예외: " + error);

        //약 3초 기다리고 포기했는지 (락이 풀리는 5초까지 기다리지 않았는지)
        assertTrue(elapsed[0] >= 2500 && elapsed[0] < 5000, "대기 시간: " + elapsed[0] + "ms");

        //포기했으니 잔액과 원장은 그대로
        Account result = accountMapper.findById(accountA.getId());
        assertEquals(100000L, result.getBalance());
        assertEquals(1, ledgerMapper.findByAccountId(accountA.getId(), null).size());//setup입금만
    }

    //락을 3초보다 짧게 쥐고 있으면 출금은 기다렸다가 성공해야 한다
    @Test
    public void lock_wait_withdraw_test() {

        //락을 1초만 쥐고 있는 동안 출금 시도
        long[] elapsed = new long[1];
        Exception error = withdrawWhileLocked(1000L, elapsed);

        //락이 풀린 뒤 출금이 성공해야 함
        assertNull(error, "출금이 실패함: " + error);

        //락이 풀릴 때까지(약 1초) 기다렸다가 처리됐는지
        assertTrue(elapsed[0] >= 800, "대기 시간: " + elapsed[0] + "ms");

        //잔액과 원장이 출금만큼 바뀜
        Account result = accountMapper.findById(accountA.getId());
        assertEquals(100000L - 16500L, result.getBalance());

        List<Ledger> ledgers = ledgerMapper.findByAccountId(accountA.getId(), null);
        assertEquals(2, ledgers.size());//setup입금 + 출금
        assertEquals("WITHDRAW", ledgers.get(1).getType());
        assertEquals(100000L - 16500L, ledgers.get(1).getBalanceAfter());
    }

    //holdMillis 동안 계좌 A의 락을 쥐고 있는 사이에 출금을 시도한다
    //출금이 실패하면 그 예외를, 성공하면 null을 돌려준다. 출금에 걸린 시간은 elapsed[0]에 담는다
    private Exception withdrawWhileLocked(long holdMillis, long[] elapsed) {

        CountDownLatch locked = new CountDownLatch(1);     //락 잡는 스레드가 "잡았다"고 알리는 신호
        CountDownLatch holderDone = new CountDownLatch(1); //락 잡는 스레드가 끝났다는 신호
        CountDownLatch withdrawDone = new CountDownLatch(1); //출금 스레드가 끝났다는 신호

        AtomicReference<Exception> holderError = new AtomicReference<>();
        AtomicReference<Exception> withdrawError = new AtomicReference<>();

        //1. 락 잡는 스레드
        //   트랜잭션은 그걸 연 스레드에만 묶이기 때문에, 이 스레드 안에서 직접 연다
        Thread holder = new Thread(() -> {
            try {
                //람다가 실행되는 동안만 트랜잭션이 열려 있음 → 람다가 끝나면 커밋되면서 락이 풀림
                transactionTemplate.executeWithoutResult(status -> {
                    accountMapper.findByIdForUpdate(accountA.getId()); //잠금 (잔액은 안 바꿈)
                    locked.countDown();                               //잡았다고 알림

                    try {
                        Thread.sleep(holdMillis);                     //락을 쥔 채로 버팀
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();           //인터럽트 상태 복원
                        throw new RuntimeException(e);                //트랜잭션 롤백 → 락 해제
                    }
                });
            } catch (Exception e) {
                holderError.set(e);
            } finally {
                locked.countDown();     //잠그다 실패해도 테스트 스레드가 멈추지 않게
                holderDone.countDown();
            }
        });

        //2. 출금 스레드 (락에 막히는 쪽)
        Thread withdraw = new Thread(() -> {
            long begin = System.currentTimeMillis();
            try {
                depositWithdrawService.withdrawService(accountA.getAccountNumber(), 16500L);
            } catch (Exception e) {
                withdrawError.set(e);
            } finally {
                elapsed[0] = System.currentTimeMillis() - begin;
                withdrawDone.countDown();
            }
        });

        try {
            //락을 먼저 확실히 잡게 한 뒤에 출금을 출발시킴 (start 순서만으로는 보장 안 됨)
            holder.start();
            assertTrue(locked.await(5, TimeUnit.SECONDS), "락을 못 잡음");
            assertNull(holderError.get(), "락 잡는 스레드 실패: " + holderError.get());

            withdraw.start();

            //출금 스레드와 락 잡는 스레드가 둘 다 끝날 때까지 기다림
            //락 잡는 스레드가 끝나야 락이 풀려서 다음 테스트 셋업(DELETE)이 막히지 않음
            assertTrue(withdrawDone.await(10, TimeUnit.SECONDS), "출금 스레드가 끝나지 않음");
            assertTrue(holderDone.await(10, TimeUnit.SECONDS), "락 잡는 스레드가 끝나지 않음");
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }

        assertNull(holderError.get(), "락 잡는 스레드 실패: " + holderError.get());
        return withdrawError.get();
    }
}
