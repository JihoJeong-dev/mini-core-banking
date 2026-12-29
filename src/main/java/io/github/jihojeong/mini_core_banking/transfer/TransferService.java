package io.github.jihojeong.mini_core_banking.transfer;

import io.github.jihojeong.mini_core_banking.account.Account;
import io.github.jihojeong.mini_core_banking.account.AccountMapper;
import io.github.jihojeong.mini_core_banking.account.AccountNotFoundException;
import io.github.jihojeong.mini_core_banking.account.InsufficientBalanceException;
import io.github.jihojeong.mini_core_banking.ledger.Ledger;
import io.github.jihojeong.mini_core_banking.ledger.LedgerMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TransferService {

    @Autowired
    AccountMapper accountMapper;
    @Autowired
    LedgerMapper ledgerMapper;

    @Autowired
    TransferIdempotencyMapper  transferIdempotencyMapper;


    @Transactional
    public TransferLedger transferService(String senderAccountNumber, String receiverAccountNumber, Long amount, String idempotencyKey) {

        Account sender, receiver, afterLockSender, afterLockReceiver;
        Long senderBalance, receiverBalance, firstTransactionNo;

        if (idempotencyKey == null || idempotencyKey.isBlank()|| idempotencyKey.length() > 36) {
            throw new IllegalArgumentException("멱등키값이 잘못 되었습니다.");
        }

        //Oracle이 Mybatis 의 OTHER 값을 못받아서 NULL 검사를 미리 진행
        if (senderAccountNumber == null) {
            throw new IllegalArgumentException("출금계좌번호 형식이 잘못됐습니다.");
        }

        if (receiverAccountNumber == null) {
            throw new IllegalArgumentException("입금계좌번호 형식이 잘못됐습니다.");
        }

        sender = accountMapper.findByAccountNumber(senderAccountNumber);
        receiver = accountMapper.findByAccountNumber(receiverAccountNumber);

        if (receiver == null) {
            throw new AccountNotFoundException("존재하지 않는 계좌번호 입니다.");
        }

        if (sender == null) {
            throw new AccountNotFoundException("존재하지 않는 계좌번호 입니다.");
        }
        if (sender.getAccountNumber().equals(receiver.getAccountNumber())) {
            throw new IllegalArgumentException("자신의 계좌로 입금은 불가능합니다.");
        }

        if (amount == null || amount <= 0) {
            throw new IllegalArgumentException("이체액은 0원보다 커야합니다");
        }

        //sender, receiver에 락걸기
        if(sender.getId() < receiver.getId()) {
            afterLockSender = accountMapper.findByIdForUpdate(sender.getId());
            afterLockReceiver = accountMapper.findByIdForUpdate(receiver.getId());
        }
        else {
            afterLockReceiver=  accountMapper.findByIdForUpdate(receiver.getId());
            afterLockSender = accountMapper.findByIdForUpdate(sender.getId());
        }

        //멱등키 체크
        firstTransactionNo = transferIdempotencyMapper.findTransactionNo(idempotencyKey);

        if(firstTransactionNo != null) {

            List<Ledger> ledger;

            ledger = ledgerMapper.findByTransactionNo(firstTransactionNo);

            TransferLedger transferLedger;

            if (ledger.get(0).getType().equals("TRANSFER_IN")) {
                transferLedger = new TransferLedger(ledger.get(1), ledger.get(0));
            }
            else {
                transferLedger = new TransferLedger(ledger.get(0), ledger.get(1));
            }

            //같은 요청이 아닌것을 거르기위함
            if(!transferLedger.getReceiverLedger().getAccountId().equals(receiver.getId()) ||
                    !transferLedger.getSenderLedger().getAccountId().equals(sender.getId()) ||
                        !transferLedger.getReceiverLedger().getAmount().equals(amount)) {
                throw new IllegalArgumentException("이미 다른 이체에 사용된 멱등키입니다.");
            }


            return transferLedger;
        }


        String senderStatus = afterLockSender.getStatus();
        String receiverStatus = afterLockReceiver.getStatus();

        if (!senderStatus.equals("ACTIVE")) {
            if (senderStatus.equals("SUSPENDED")) {
                throw new IllegalStateException("거래 정지된 계좌입니다");
            } else if (senderStatus.equals("CLOSED")) {
                throw new IllegalStateException("해지된 계좌 입니다");
            }
            else {
                throw new IllegalStateException("출금 할 수 없는 상태의 계좌 입니다.");
            }
        }

        if (!receiverStatus.equals("ACTIVE")) {
            if (receiverStatus.equals("SUSPENDED")) {
                throw new IllegalStateException("상대 계좌가 거래 정지된 계좌입니다");
            } else if (receiverStatus.equals("CLOSED")) {
                throw new IllegalStateException("상대 계좌가 해지된 계좌 입니다");
            }
            else {
                throw new IllegalStateException("입금 할 수 없는 상태의 계좌 입니다.");
            }
        }

        senderBalance = afterLockSender.getBalance();
        receiverBalance =  afterLockReceiver.getBalance();

        if(senderBalance - amount < 0) {
            throw new InsufficientBalanceException("계좌 잔액이 부족합니다.");
        }

        //원장 생성
        Ledger senderLedger =  new Ledger(), receiverLedger = new Ledger();
        TransferLedger transferLedger = new TransferLedger(senderLedger, receiverLedger);
        int update;
        update = accountMapper.updateBalance(sender.getId(),senderBalance - amount);

        if (update != 1) {
            throw new IllegalStateException("잔액 변경에 실패했습니다.");
        }

        Long transactionNo = ledgerMapper.nextTransactionNoSeq();

        //멱등키 넣기
        transferIdempotencyMapper.insert(idempotencyKey, transactionNo);


        //sender 원장 생성
        senderLedger.setAccountId(afterLockSender.getId());
        senderLedger.setTransactionNo(transactionNo);
        senderLedger.setType("TRANSFER_OUT");
        senderLedger.setAmount(amount);
        senderLedger.setBalanceAfter(senderBalance - amount);
        senderLedger.setCounterpartyAccountId(afterLockReceiver.getId());

        ledgerMapper.insert(senderLedger);

        update = accountMapper.updateBalance(afterLockReceiver.getId(),receiverBalance + amount);

        if (update != 1) {
            throw new IllegalStateException("잔액 변경에 실패했습니다.");
        }

        receiverLedger.setAccountId(afterLockReceiver.getId());
        receiverLedger.setTransactionNo(transactionNo);
        receiverLedger.setType("TRANSFER_IN");
        receiverLedger.setAmount(amount);
        receiverLedger.setBalanceAfter(receiverBalance + amount);
        receiverLedger.setCounterpartyAccountId(afterLockSender.getId());

        ledgerMapper.insert(receiverLedger);

        return transferLedger;

    }

}
