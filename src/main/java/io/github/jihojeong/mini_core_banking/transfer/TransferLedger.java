package io.github.jihojeong.mini_core_banking.transfer;

import io.github.jihojeong.mini_core_banking.ledger.Ledger;

public class TransferLedger {

    private final Ledger senderLedger;
    private final Ledger receiverLedger;

    public TransferLedger(Ledger senderLedger, Ledger receiverLedger) {
        this.senderLedger = senderLedger;
        this.receiverLedger = receiverLedger;
    }

    public Ledger getSenderLedger() {
        return senderLedger;
    }

    public Ledger getReceiverLedger() {
        return receiverLedger;
    }
}