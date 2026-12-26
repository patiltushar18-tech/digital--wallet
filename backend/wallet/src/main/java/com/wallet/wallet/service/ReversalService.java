package com.wallet.wallet.service;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.wallet.wallet.entity.AccountType;
import com.wallet.wallet.entity.Direction;
import com.wallet.wallet.entity.LedgerEntry;
import com.wallet.wallet.entity.Transaction;
import com.wallet.wallet.entity.TxType;
import com.wallet.wallet.repository.AccountRepository;
import com.wallet.wallet.repository.LedgerEntryRepository;
import com.wallet.wallet.repository.TransactionRepository;

@Service
public class ReversalService {

    private final LedgerService ledger;
    private final TransactionRepository txRepo;
    private final LedgerEntryRepository entries;
    private final AccountRepository accounts;

    public ReversalService(LedgerService ledger, TransactionRepository txRepo,
                           LedgerEntryRepository entries, AccountRepository accounts) {
        this.ledger = ledger;
        this.txRepo = txRepo;
        this.entries = entries;
        this.accounts = accounts;
    }

    @Transactional
    public Map<String, Object> reverse(Long userId, Long transactionId) {
        Transaction original = txRepo.findById(transactionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));

        if (original.getType() != TxType.TRANSFER)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only transfers can be refunded");
        if (txRepo.existsByReversalOf(transactionId))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This transaction was already refunded");

        List<LedgerEntry> rows = entries.findByTransactionId(transactionId);
        Long senderId = rows.stream().filter(e -> e.getDirection() == Direction.DEBIT)
                .map(LedgerEntry::getAccountId).findFirst().orElseThrow();
        LedgerEntry credit = rows.stream().filter(e -> e.getDirection() == Direction.CREDIT)
                .findFirst().orElseThrow();
        Long receiverId = credit.getAccountId();

        Long myAccountId = accounts.findIdByUserIdAndType(userId, AccountType.USER)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet not found"));
        if (!myAccountId.equals(receiverId))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the receiver can refund this payment");

        // money flows back: receiver -> sender. The UNIQUE reversal_of column makes a double
        // refund impossible even if two requests arrive at the same instant.
        Transaction reversal = ledger.post(TxType.REVERSAL, receiverId, senderId,
                credit.getAmount(), "Refund of #" + transactionId, transactionId);

        return Map.of("reference", reversal.getReference(),
                "refundedTransactionId", transactionId,
                "amount", credit.getAmount(),
                "status", "REFUNDED");
    }
}