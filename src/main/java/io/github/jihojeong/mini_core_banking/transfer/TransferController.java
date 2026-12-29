package io.github.jihojeong.mini_core_banking.transfer;

import io.github.jihojeong.mini_core_banking.ledger.TransactionResponse;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TransferController {

    private final TransferService transferService;

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    //이체

    @PostMapping("/transfer")
    public TransactionResponse transfer(@RequestHeader("Idempotency-Key") String idempotencyKey, @RequestBody TransferRequest request) {
        TransferLedger transferLedger;
        transferLedger = transferService.transferService(request.getSender(), request.getReceiver(), request.getAmount(),idempotencyKey);

        return new TransactionResponse(transferLedger.getSenderLedger());


    }

}
