package io.github.jihojeong.mini_core_banking.ledger;


import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface LedgerMapper {

    Long nextTransactionNoSeq();
    void insert(Ledger ledger);
    List<Ledger> findByAccountId(@Param("accountId") Long accountId, @Param("type") String type);
    //인자가 둘 이상이므로 Param을 사용해 인자 이름을 구분해준다
    List<LedgerHistory> findHistory(@Param("accountId") Long accountId, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate,
                                   @Param("firstType") String firstType, @Param("secondType") String secondType,
                                   @Param("row") Long row,@Param("lastDate") LocalDateTime lastDate, @Param("lastId") Long lastId);

    List<Ledger> findByTransactionNo(Long transactionNo);

}
