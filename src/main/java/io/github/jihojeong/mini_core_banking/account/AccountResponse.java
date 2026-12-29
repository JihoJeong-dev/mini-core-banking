package io.github.jihojeong.mini_core_banking.account;

import java.time.LocalDateTime;

//계좌 개설, 조회 응답
public class AccountResponse {

    private final String accountNumber;
    private final String ownerName;
    private final Long balance;
    private final String status;
    private final LocalDateTime createdAt;

    public AccountResponse(Account account) {
        this.accountNumber = account.getAccountNumber();
        this.ownerName = account.getOwnerName();
        this.balance = account.getBalance();
        this.status = account.getStatus();
        this.createdAt = account.getCreatedAt();
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public Long getBalance() {
        return balance;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
