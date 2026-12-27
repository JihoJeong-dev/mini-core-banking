package io.github.jihojeong.mini_core_banking.reconciliation;

//잔액이 원장과 다른 계좌
public class BalanceMismatch {

    private Long accountId; //계좌 id
    private Long balance; //계좌 잔액
    private Long ledgerBalance; //원장으로 본 잔액

    public Long getAccountId() {
        return accountId;
    }

    public void setAccountId(Long accountId) {
        this.accountId = accountId;
    }

    public Long getBalance() {
        return balance;
    }

    public void setBalance(Long balance) {
        this.balance = balance;
    }

    public Long getLedgerBalance() {
        return ledgerBalance;
    }

    public void setLedgerBalance(Long ledgerBalance) {
        this.ledgerBalance = ledgerBalance;
    }
}
