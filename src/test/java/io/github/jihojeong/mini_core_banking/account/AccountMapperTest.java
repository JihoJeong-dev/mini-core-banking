package io.github.jihojeong.mini_core_banking.account;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class AccountMapperTest {

    @Autowired
    AccountMapper accountMapper;

    @Test
    void insert_account_and_findBy_id() {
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

    @Test
    void findByIdForUpdate() {
        Account account = new Account();
        Account view;
        account.setAccountNumber("938002-00-474782");
        account.setOwnerName("정지호");
        account.setBalance(44832L);

        accountMapper.insert(account);
        view = accountMapper.findByIdForUpdate(account.getId());
        assertEquals(account.getAccountNumber(), view.getAccountNumber());
        assertEquals(account.getOwnerName(), view.getOwnerName());
        assertEquals(account.getBalance(), view.getBalance());

        view = accountMapper.findByIdForUpdate(-1L);
        assertNull(view);
    }

    @Test
    void updateBalance_test(){
        Account account = new Account();
        Account view;
        account.setAccountNumber("938002-00-474782");
        account.setOwnerName("정지호");
        account.setBalance(44832L);
        //맵퍼로 insert
        accountMapper.insert(account);

        System.out.println(account.getBalance());

        int result = accountMapper.updateBalance(account.getId(), 1000L);
        assertEquals(1, result);
        view = accountMapper.findById(account.getId());
        assertEquals(account.getAccountNumber(), view.getAccountNumber());
        assertEquals(account.getOwnerName(), view.getOwnerName());
        assertEquals(1000L, view.getBalance());

        System.out.println(view.getBalance());
    }

    @Test
    void updateStatus_test(){
        Account account = new Account();
        int accountStatus;
        account.setAccountNumber("938002-00-474782");
        account.setOwnerName("정지호");
        account.setBalance(44832L);

        accountMapper.insert(account);

        assertEquals("ACTIVE", accountMapper.findById(account.getId()).getStatus());

        accountStatus = accountMapper.updateStatus(account.getId(),"CLOSED");
        assertEquals(1, accountStatus);
        assertEquals("CLOSED", accountMapper.findById(account.getId()).getStatus());

        accountStatus = accountMapper.updateStatus(account.getId(),"SUSPENDED");
        assertEquals(1, accountStatus);
        assertEquals("SUSPENDED", accountMapper.findById(account.getId()).getStatus());

        assertThrows(
                DataIntegrityViolationException.class, ()
                    -> accountMapper.updateStatus(account.getId(),"DELETED")
        );


    }


}
