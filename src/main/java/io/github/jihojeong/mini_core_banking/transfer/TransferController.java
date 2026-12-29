package io.github.jihojeong.mini_core_banking.transfer;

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
    public TransferLedger transfer(@RequestHeader("Idempotency-Key") String IdempotencyKey, @RequestBody TransferRequest request) {
        return transferService.transferService(request.getSender(), request.getReceiver(), request.getAmount(),IdempotencyKey);
    }

}
