package io.github.jihojeong.mini_core_banking.account;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AccountMapper {
    void insert(Account account);
    Account findById(Long id);
    Account findByIdForUpdate(Long id);
    int updateBalance(@Param("accountId")  Long accountId, @Param("balance") Long balance);
    int updateStatus(@Param("accountId")  Long accountId, @Param("status") String status);
    Long nextAccountSequence();
    Account findByAccountNumber(String accountNumber);
}
