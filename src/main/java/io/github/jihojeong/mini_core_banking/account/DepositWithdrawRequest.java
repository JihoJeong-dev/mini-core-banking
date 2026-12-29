package io.github.jihojeong.mini_core_banking.account;

//입금, 출금 요청
public class DepositWithdrawRequest {

    private String accountNumber;
    private Long amount;

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public Long getAmount() {
        return amount;
    }

    public void setAmount(Long amount) {
        this.amount = amount;
    }
}
