package io.github.jihojeong.mini_core_banking.account;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {

    private static final String BRANCH_CODE = "110001";
    private static final String PRODUCT_CODE = "01";

    private final AccountMapper accountMapper;

    public AccountService(AccountMapper accountMapper) {
        this.accountMapper = accountMapper;
    }

    @Transactional
    public Account open(String ownerName) {
        if (ownerName == null || ownerName.isBlank()) {
            throw new IllegalArgumentException("예금주 이름은 비어 있을 수 없습니다.");
        }

        Long seq = accountMapper.nextAccountSequence();
        String accountNumber = String.format("%s-%s-%06d", BRANCH_CODE, PRODUCT_CODE, seq);

        Account account = new Account();
        account.setAccountNumber(accountNumber);
        account.setOwnerName(ownerName);
        account.setBalance(0L);

        accountMapper.insert(account);
        account = accountMapper.findById(account.getId());
        return account;
    }

    @Transactional
    public Account getAccount(String accountNumber) {
        Account account = accountMapper.findByAccountNumber(accountNumber);

        if (account == null) {
            throw new AccountNotFoundException("존재하지 않는 계좌입니다.");
        }
        return account;
    }
}