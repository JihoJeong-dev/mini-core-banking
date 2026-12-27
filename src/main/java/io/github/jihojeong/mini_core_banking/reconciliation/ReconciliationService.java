package io.github.jihojeong.mini_core_banking.reconciliation;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ReconciliationService {

    @Autowired
    ReconciliationMapper reconciliationMapper;


    public ReconciliationResult reconcile() {
        ReconciliationResult reconciliationResult;

        List<TransferMismatch> transferMismatch;
        List<BalanceMismatch> lastBalanceMismatch, sumBalanceMismatch;

        transferMismatch = reconciliationMapper.findTransferMismatch();
        sumBalanceMismatch = reconciliationMapper.findSumBalanceMismatch();
        lastBalanceMismatch = reconciliationMapper.findLastBalanceMismatch();

        reconciliationResult = new ReconciliationResult(transferMismatch, lastBalanceMismatch, sumBalanceMismatch);


        return reconciliationResult;

    }
}
