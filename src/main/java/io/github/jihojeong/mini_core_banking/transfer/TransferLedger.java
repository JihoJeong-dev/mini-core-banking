package io.github.jihojeong.mini_core_banking.transfer;

import io.github.jihojeong.mini_core_banking.ledger.Ledger;

public class TransferLedger {

    private final Ledger sender;
    private final Ledger receiver;

    public TransferLedger(Ledger sender, Ledger receiver) {
        this.sender = sender;
        this.receiver = receiver;
    }

    public Ledger getSender() {
        return sender;
    }

    public Ledger getReceiver() {
        return receiver;
    }
}