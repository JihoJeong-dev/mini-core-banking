package io.github.jihojeong.mini_core_banking.account;

import io.github.jihojeong.mini_core_banking.ledger.Ledger;
import io.github.jihojeong.mini_core_banking.ledger.TransactionResponse;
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
    public TransactionResponse depositService(@RequestBody DepositWithdrawRequest request) {
        Ledger depositLedger = depositWithdrawService.depositService(request.getAccountNumber(), request.getAmount());
        return new TransactionResponse(depositLedger);

    }

    //출금
    @PostMapping("/withdraw")
    public TransactionResponse withdrawService(@RequestBody DepositWithdrawRequest request) {
        Ledger withdrawLedger = depositWithdrawService.withdrawService(request.getAccountNumber(), request.getAmount());
        return new TransactionResponse(withdrawLedger);
    }

}
