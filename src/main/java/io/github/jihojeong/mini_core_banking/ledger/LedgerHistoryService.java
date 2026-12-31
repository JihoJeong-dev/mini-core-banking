package io.github.jihojeong.mini_core_banking.ledger;

import io.github.jihojeong.mini_core_banking.account.Account;
import io.github.jihojeong.mini_core_banking.account.AccountMapper;
import io.github.jihojeong.mini_core_banking.account.AccountNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class LedgerHistoryService {

    @Autowired
    AccountMapper accountMapper;
    @Autowired
    LedgerMapper ledgerMapper;


    public HistoryPage getHistory(String accountNumber, LocalDate startDate, LocalDate endDate, HistoryType type,
                                  LocalDateTime cursorTime, Long cursorId) {

        Account account;
        String firstType, secondType;
        List<LedgerHistory> ledgerHistory;
        HistoryPage historyPage;


        LocalDateTime startTime, endTime;

        //입력 검증
        if (accountNumber == null || startDate == null || endDate == null || type == null) {
            throw new IllegalArgumentException("입력값을 다시 확인해 주세요.");
        }
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("시작일과 종료일을 확인하세요.");
        }

        if (endDate.isAfter(startDate.plusYears(2))) {
            throw new IllegalArgumentException("최대 조회기간은 2년 입니다.");
        }
        //커서는 시각과 id가 같이 와야함
        if ((cursorTime == null) != (cursorId == null)) {
            throw new IllegalArgumentException("커서 값을 확인하세요.");
        }
        //계좌 유 무 검사

        account = accountMapper.findByAccountNumber(accountNumber);

        if (account == null){
            throw new AccountNotFoundException("존재하지 않는 계좌입니다.");
        }
        //날짜 -> 시각
        startTime = startDate.atStartOfDay();
        endTime = endDate.atStartOfDay().plusDays(1);
        //구분 -> 원장 타입 두 개
        if (type.equals(HistoryType.DEPOSIT)) {
            firstType = "DEPOSIT";
            secondType = "TRANSFER_IN";
        }
        else if (type.equals(HistoryType.WITHDRAW)) {
            firstType = "WITHDRAW";
            secondType = "TRANSFER_OUT";
        }
        else {
            firstType = null;
            secondType = null;
        }
        //21건 조회 -> 20건 + 다음이 더 있는지

        ledgerHistory = ledgerMapper.findHistory(account.getId(),startTime,endTime,firstType,secondType,21L,cursorTime,cursorId);

        if (ledgerHistory.size() > 20) {
            historyPage = new HistoryPage(ledgerHistory.subList(0, 20), true);
        }
        else {
            historyPage = new HistoryPage(ledgerHistory, false);
        }

        return historyPage;
    }

}
