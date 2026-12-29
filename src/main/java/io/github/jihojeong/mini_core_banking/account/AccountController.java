package io.github.jihojeong.mini_core_banking.account;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    //계좌 조회
    @GetMapping("/accounts/{accountNumber}")
    public AccountResponse getAccount(@PathVariable String accountNumber) {
        Account account = accountService.getAccount(accountNumber);
        return new AccountResponse(account);
    }

    //계좌 개설
    @PostMapping("/accounts")
    public AccountResponse openAccount(@RequestBody OpenAccountRequest request) {
        Account account = accountService.open(request.getOwnerName());
        return new AccountResponse(account);
    }

}
