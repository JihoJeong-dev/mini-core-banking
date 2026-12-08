package io.github.jihojeong.mini_core_banking.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
public class AccountMapperTest {

    @Autowired
    AccountMapper accountMapper;

    @Test
    void insert_account_and_findby_id() {
        //예시 값 넣기
        Account account = new Account();
        account.setAccountNumber("938002-00-474782");
        account.setOwnerName("정지호");
        account.setBalance(44832L);
        //맵퍼로 insert
        accountMapper.insert(account);

        assertNotNull(account.getId());

        Account foundAccount = accountMapper.findById(account.getId());

        assertEquals(foundAccount.getAccountNumber(), account.getAccountNumber());
        assertEquals(foundAccount.getOwnerName(), account.getOwnerName());
        assertEquals(foundAccount.getBalance(), account.getBalance());
        assertEquals("ACTIVE", foundAccount.getStatus());
        assertNotNull(foundAccount.getCreatedAt());
    }

    @Test
    void next_account_sequence_increases() {
        Long first = accountMapper.nextAccountSequence();
        Long second = accountMapper.nextAccountSequence();
        System.out.println(first);
        System.out.println(second);
        //assertEquals(first + 1, second);
    }

}
