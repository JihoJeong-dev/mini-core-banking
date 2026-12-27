package io.github.jihojeong.mini_core_banking.transfer;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface TransferIdempotencyMapper {

    //번호표 확인
    Long findTransactionNo(String idempotencyKey);
    //번호표 기록
    void insert(@Param("idempotencyKey") String idempotencyKey, @Param("transactionNo") Long transactionNo);

}
