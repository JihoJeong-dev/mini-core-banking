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
            throw new IllegalArgumentException("입금액이 존재하지 않습니다");
        }
        //행 잠금
        Account afterLockAccount = accountMapper.findByIdForUpdate(account.getId());
        Long afterLockBalance = afterLockAccount.getBalance();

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

}
