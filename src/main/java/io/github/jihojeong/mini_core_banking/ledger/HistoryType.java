package io.github.jihojeong.mini_core_banking.ledger;

//거래내역 조회 구분 (입금, 출금은 이체 포함)
public enum HistoryType {
    ALL,
    DEPOSIT,
    WITHDRAW
}
