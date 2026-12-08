package io.github.jihojeong.mini_core_banking.account;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class AccountServiceTest {

    @Autowired
    private AccountService accountService;

    @Test
    void open_creates_account_with_number_format_and_zero_balance() {
        Account account = accountService.open("정지호");

        assertNotNull(account.getId());
        assertTrue(account.getAccountNumber().matches("110001-01-\\d{6}"));
        assertEquals("정지호", account.getOwnerName());
        assertEquals(0L, account.getBalance());
    }

    @Test
    void open_with_blank_name_throws() {
        assertThrows(IllegalArgumentException.class, () -> accountService.open(" "));
    }

    @Test
    void open_twice_gives_different_account_numbers() {
        Account first = accountService.open("A");
        Account second = accountService.open("B");

        assertNotEquals(first.getAccountNumber(), second.getAccountNumber());
    }
}