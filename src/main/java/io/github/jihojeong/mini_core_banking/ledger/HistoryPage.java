package io.github.jihojeong.mini_core_banking.ledger;

import java.util.List;

//거래내역 한 화면 (목록 + 다음이 더 있는지)
public class HistoryPage {

    private final List<LedgerHistory> histories;
    private final boolean hasNext;

    public HistoryPage(List<LedgerHistory> histories, boolean hasNext) {
        this.histories = histories;
        this.hasNext = hasNext;
    }

    public List<LedgerHistory> getHistories() {
        return histories;
    }

    public boolean isHasNext() {
        return hasNext;
    }
}
