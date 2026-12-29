package io.github.jihojeong.mini_core_banking.account;

import io.github.jihojeong.mini_core_banking.ledger.Ledger;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DepositWithdrawController {

    private final DepositWithdrawService depositWithdrawService;

    public DepositWithdrawController(DepositWithdrawService depositWithdrawService) {
        this.depositWithdrawService = depositWithdrawService;
    }

    //입금
    @PostMapping("/deposit")
    public Ledger depositService(@RequestBody DepositWithdrawRequest request) {
        return depositWithdrawService.depositService(request.getAccountNumber(), request.getAmount());
    }

    //출금
    @PostMapping("/withdraw")
    public Ledger withdrawService(@RequestBody DepositWithdrawRequest request) {
        return depositWithdrawService.withdrawService(request.getAccountNumber(), request.getAmount());
    }

}
