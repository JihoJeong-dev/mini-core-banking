package io.github.jihojeong.mini_core_banking.account;

import io.github.jihojeong.mini_core_banking.ledger.Ledger;
import io.github.jihojeong.mini_core_banking.ledger.LedgerMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DepositWithdrawService {

    @Autowired
    AccountMapper accountMapper;
    @Autowired
    LedgerMapper ledgerMapper;


    @Transactional
    public Ledger depositService(String accountNumber, Long amount) {

        Account account = accountMapper.findByAccountNumber(accountNumber);
        int update;

        if (account == null) {
            throw new IllegalArgumentException("존재하지 않는 계좌입니다.");
        }

        if (amount == null || amount <= 0) {
            throw new IllegalArgumentException("입금액은 0원보다 커야합니다");
        }


        //행 잠금
        Account afterLockAccount = accountMapper.findByIdForUpdate(account.getId());
        Long afterLockBalance = afterLockAccount.getBalance();

        //계좌 상태 확인
        String accountStatus = afterLockAccount.getStatus();
        if (!accountStatus.equals("ACTIVE")) {
            if (accountStatus.equals("SUSPENDED")) {
                throw new IllegalStateException("거래 정지된 계좌입니다");
            } else if (accountStatus.equals("CLOSED")) {
                throw new IllegalStateException("해지된 계좌 입니다");
            }
            else {
                throw new IllegalStateException("입금 할 수 없는 상태의 계좌 입니다.");
            }
        }

        //잔액 변경
        Long sumAmount = amount + afterLockBalance;
        update = accountMapper.updateBalance(account.getId(), sumAmount);

        if (update != 1) {
            throw new IllegalStateException("잔액 변경에 실패했습니다.");
        }

        Ledger depositLedger = new Ledger();

        depositLedger.setAccountId(account.getId());
        depositLedger.setTransactionNo(ledgerMapper.nextTransactionNoSeq());
        depositLedger.setType("DEPOSIT");
        depositLedger.setAmount(amount);
        depositLedger.setBalanceAfter(sumAmount);
        depositLedger.setCounterpartyAccountId(null);

        ledgerMapper.insert(depositLedger);

        return depositLedger;
    }

    @Transactional
    public Ledger withdrawService(String accountNumber, Long amount) {

        int update;
        String accountStatus;

        Account account = accountMapper.findByAccountNumber(accountNumber);

        if (account == null) {
            throw new IllegalArgumentException("존재하지 않는 계좌입니다.");
        }

        if (amount == null || amount <= 0) {
            throw new IllegalArgumentException("출금액은 0원보다 커야합니다");
        }

        //계좌와 출금액 확인 후 잠금
        Account afterLockAccount = accountMapper.findByIdForUpdate(account.getId());
        Long accountBalance = afterLockAccount.getBalance();
        accountStatus = afterLockAccount.getStatus();


        //계좌 검사
        if (!accountStatus.equals("ACTIVE")) {
            if (accountStatus.equals("SUSPENDED")) {
                throw new IllegalStateException("거래 정지된 계좌입니다");
            } else if (accountStatus.equals("CLOSED")) {
                throw new IllegalStateException("해지된 계좌 입니다");
            }
            else {
                throw new IllegalStateException("출금 할 수 없는 상태의 계좌 입니다.");
            }
        }



        Long afterAmount = accountBalance - amount;
        if (afterAmount < 0) {
            throw new InsufficientBalanceException("잔액이 부족합니다");
        }

        update = accountMapper.updateBalance(account.getId(), afterAmount);

        if (update != 1) {
            throw new IllegalStateException("잔액 변경에 실패했습니다.");
        }

        Ledger withdrawLedger = new Ledger();

        withdrawLedger.setAccountId(account.getId());
        withdrawLedger.setTransactionNo(ledgerMapper.nextTransactionNoSeq());
        withdrawLedger.setType("WITHDRAW");
        withdrawLedger.setAmount(amount);
        withdrawLedger.setBalanceAfter(afterAmount);
        withdrawLedger.setCounterpartyAccountId(null);

        ledgerMapper.insert(withdrawLedger);

        return withdrawLedger;

    }

}

