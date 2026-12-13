package io.github.jihojeong.mini_core_banking.account;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AccountMapper {
    void insert(Account account);
    Account findById(Long id);
    Long nextAccountSequence();
    Account findByAccountNumber(String accountNumber);
}
