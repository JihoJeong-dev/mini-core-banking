package io.github.jihojeong.mini_core_banking.reconciliation;

//짝이 안 맞는 이체
public class TransferMismatch {

    private Long transactionNo; //거래번호
    private Long ledgerCount; //원장 줄 수 (정상 2)
    private Long difference; //들어온 돈 - 나간 돈 (정상 0)

    public Long getTransactionNo() {
        return transactionNo;
    }

    public void setTransactionNo(Long transactionNo) {
        this.transactionNo = transactionNo;
    }

    public Long getLedgerCount() {
        return ledgerCount;
    }

    public void setLedgerCount(Long ledgerCount) {
        this.ledgerCount = ledgerCount;
    }

    public Long getDifference() {
        return difference;
    }

    public void setDifference(Long difference) {
        this.difference = difference;
    }
}
