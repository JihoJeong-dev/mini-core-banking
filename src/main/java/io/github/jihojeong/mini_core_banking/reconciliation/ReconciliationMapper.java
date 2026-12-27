package io.github.jihojeong.mini_core_banking.reconciliation;

import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface ReconciliationMapper {

    //1. 짝이 안 맞는 이체
    List<TransferMismatch> findTransferMismatch();
    //2. 잔액 != 마지막 원장의 balance_after
    List<BalanceMismatch> findLastBalanceMismatch();
    //3. 잔액 != 원장을 전부 더하고 뺀 값
    List<BalanceMismatch> findSumBalanceMismatch();

}
