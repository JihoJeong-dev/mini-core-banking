package io.github.jihojeong.mini_core_banking.ledger;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;

@RestController
public class LedgerHistoryController {

    private final LedgerHistoryService ledgerHistoryService;

    public LedgerHistoryController(LedgerHistoryService ledgerHistoryService) {
        this.ledgerHistoryService = ledgerHistoryService;
    }

    //거래내역 조회
    @GetMapping("/accounts/{accountNumber}/history")
    public HistoryPage getLedgerHistory(@PathVariable String accountNumber,
                                                @RequestParam LocalDate startDate,
                                                @RequestParam LocalDate endDate,
                                                @RequestParam HistoryType type,
                                                @RequestParam(required = false) LocalDateTime cursorTime,
                                                @RequestParam(required = false) Long cursorId
                                                ) {
        return ledgerHistoryService.getHistory(accountNumber,startDate,endDate,type,cursorTime,cursorId);
    }

}
