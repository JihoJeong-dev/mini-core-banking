package io.github.jihojeong.mini_core_banking.reconciliation;

import java.util.List;

//대사 결과
public class ReconciliationResult {

    private final List<TransferMismatch> transferMismatches;       //1. 짝이 안 맞는 이체
    private final List<BalanceMismatch> lastBalanceMismatches;     //2. 마지막 원장 잔액과 다른 계좌
    private final List<BalanceMismatch> sumBalanceMismatches;      //3. 원장 합과 다른 계좌

    public ReconciliationResult(List<TransferMismatch> transferMismatches,
                                List<BalanceMismatch> lastBalanceMismatches,
                                List<BalanceMismatch> sumBalanceMismatches) {
        this.transferMismatches = transferMismatches;
        this.lastBalanceMismatches = lastBalanceMismatches;
        this.sumBalanceMismatches = sumBalanceMismatches;
    }

    //세 개 다 비어 있으면 정상
    public boolean isMatched() {
        return transferMismatches.isEmpty()
                && lastBalanceMismatches.isEmpty()
                && sumBalanceMismatches.isEmpty();
    }

    public List<TransferMismatch> getTransferMismatches() {
        return transferMismatches;
    }

    public List<BalanceMismatch> getLastBalanceMismatches() {
        return lastBalanceMismatches;
    }

    public List<BalanceMismatch> getSumBalanceMismatches() {
        return sumBalanceMismatches;
    }
}
