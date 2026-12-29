package io.github.jihojeong.mini_core_banking.ledger;

import java.time.LocalDateTime;

//입금, 출금, 이체 응답 (내 계좌의 거래 한 건)
public class TransactionResponse {

    private final Long transactionNo;
    private final String type;
    private final Long amount;
    private final Long balanceAfter;
    private final LocalDateTime createdAt;

    public TransactionResponse(Ledger ledger) {
        this.transactionNo = ledger.getTransactionNo();
        this.type = ledger.getType();
        this.amount = ledger.getAmount();
        this.balanceAfter = ledger.getBalanceAfter();
        this.createdAt = ledger.getCreatedAt();
    }

    public Long getTransactionNo() {
        return transactionNo;
    }

    public String getType() {
        return type;
    }

    public Long getAmount() {
        return amount;
    }

    public Long getBalanceAfter() {
        return balanceAfter;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
