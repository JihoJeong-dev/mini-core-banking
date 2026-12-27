package io.github.jihojeong.mini_core_banking.transfer;

import io.github.jihojeong.mini_core_banking.account.Account;
import io.github.jihojeong.mini_core_banking.account.AccountMapper;
import io.github.jihojeong.mini_core_banking.account.AccountService;
import io.github.jihojeong.mini_core_banking.account.DepositWithdrawService;
import io.github.jihojeong.mini_core_banking.ledger.Ledger;
import io.github.jihojeong.mini_core_banking.ledger.LedgerMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class TransferConcurrencyTest {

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
    public void transfer_concurrency_test() {

        Account afterA ,afterB ;

        List<Long> AtoB = new ArrayList<>();
        List<Long> BtoA = new ArrayList<>();

        List<Ledger> ledgerAtoB_In = new ArrayList<>();
        List<Ledger> ledgerAtoB_Out = new ArrayList<>();
        List<Ledger> ledgerBtoA_In = new ArrayList<>();
        List<Ledger> ledgerBtoA_Out = new ArrayList<>();

        ConcurrentLinkedQueue<Exception> errorList = new ConcurrentLinkedQueue<>();

        List<Thread> transfer = new ArrayList<>();

        CountDownLatch ready = new CountDownLatch(10);
        CountDownLatch done = new CountDownLatch(10);

        //A -> B 이체 스레드
        for (int i = 0; i < 5; i++) {

            Long value;

            value = ThreadLocalRandom.current().nextLong(1000L, 2000L);
            AtoB.add(value);
            transfer.add(new Thread(() -> {

                ready.countDown();
                try {
                    ready.await();
                    transferService.transferService(accountA.getAccountNumber(), accountB.getAccountNumber(), value, UUID.randomUUID().toString());
                } catch (InterruptedException e) {
                    errorList.add(e);
                    // await 중 인터럽트되면 예외가 던져지면서 인터럽트 상태가 지워짐
                    // 멈추라는 요청이 있었다는 걸 남기려고 다시 켜 둠 테스트 스레드에는 errorList로 관리
                    Thread.currentThread().interrupt();
                } catch (RuntimeException e) {
                    // 이체 실패 기록
                    errorList.add(e);
                } finally {
                    done.countDown();
                }
            }));
        }

        //B -> A 이체 스레드
        for (int i = 0; i < 5; i++) {

            Long value;

            value = ThreadLocalRandom.current().nextLong(1000L, 2000L);
            BtoA.add(value);
            transfer.add(new Thread(() -> {

                ready.countDown();
                try {
                    ready.await();
                    transferService.transferService(accountB.getAccountNumber(), accountA.getAccountNumber(), value, UUID.randomUUID().toString());
                } catch (InterruptedException e) {
                    errorList.add(e);
                    // await 중 인터럽트되면 예외가 던져지면서 인터럽트 상태가 지워짐
                    // 멈추라는 요청이 있었다는 걸 남기려고 다시 켜 둠 테스트 스레드에는 errorList로 관리
                    Thread.currentThread().interrupt();
                } catch (RuntimeException e) {
                    // 이체 실패 기록
                    errorList.add(e);
                } finally {
                    done.countDown();
                }
            }));
        }

        for (Thread thread : transfer) {
            thread.start();
        }
        try {
            assertTrue(done.await(5, TimeUnit.SECONDS), "5초 안에 모든 스레드가 끝나지 않음");
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        } finally {
            //이체 실패 출력
            System.out.println("실패 " + errorList.size() + "건");
            for (Exception e : errorList) {
                System.out.println(e);
            }
        }

        assertEquals(0, errorList.size());

        afterA = accountMapper.findById(accountA.getId());
        afterB = accountMapper.findById(accountB.getId());

        ledgerAtoB_In = ledgerMapper.findByAccountId(accountA.getId(), "TRANSFER_IN");
        ledgerAtoB_Out = ledgerMapper.findByAccountId(accountA.getId(), "TRANSFER_OUT");

        assertEquals(5, ledgerAtoB_In.size());
        assertEquals(5, ledgerAtoB_Out.size());

        ledgerBtoA_In = ledgerMapper.findByAccountId(accountB.getId(), "TRANSFER_IN");
        ledgerBtoA_Out = ledgerMapper.findByAccountId(accountB.getId(), "TRANSFER_OUT");

        assertEquals(5, ledgerBtoA_In.size());
        assertEquals(5, ledgerBtoA_Out.size());

        long sumAtoB = AtoB.stream().mapToLong(Long::longValue).sum();
        long sumBtoA = BtoA.stream().mapToLong(Long::longValue).sum();

        assertEquals(100000L-sumAtoB+sumBtoA, afterA.getBalance());
        assertEquals(50000L-sumBtoA+sumAtoB, afterB.getBalance());

    }

    //같은 키 10개 동시에 보내기
    @Test
    public void same_key_concurrency_test() {

        ConcurrentLinkedQueue<Exception> errorList = new ConcurrentLinkedQueue<>();

        List<Thread> transfer = new ArrayList<>();

        String idempotencyKey = UUID.randomUUID().toString();

        Account afterTransfer;

        CountDownLatch ready = new CountDownLatch(10);
        CountDownLatch done = new CountDownLatch(10);

        for (int i = 0; i < 10; i++) {

            transfer.add(new Thread(() -> {

                ready.countDown();
                try {
                    ready.await();
                    //이체
                    transferService.transferService(accountA.getAccountNumber(),accountB.getAccountNumber(),1000L,idempotencyKey);

                } catch (InterruptedException e) {
                    errorList.add(e);
                    Thread.currentThread().interrupt();
                } catch (RuntimeException e) {
                    // 이체 실패 기록
                    errorList.add(e);
                } finally {
                    done.countDown();
                }
            }));
        }

        for (Thread thread : transfer) {
            thread.start();
        }
        try {
            assertTrue(done.await(5, TimeUnit.SECONDS), "5초 안에 모든 스레드가 끝나지 않음");
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        } finally {
            //이체 실패 출력
            System.out.println("실패 " + errorList.size() + "건");
            for (Exception e : errorList) {
                System.out.println(e);
            }
        }
        afterTransfer =  accountMapper.findById(accountA.getId());
        assertEquals(99000L, afterTransfer.getBalance());
        assertEquals(0, errorList.size());

    }
}
