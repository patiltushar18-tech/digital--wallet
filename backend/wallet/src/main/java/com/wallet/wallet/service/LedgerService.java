package com.wallet.wallet.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.wallet.wallet.entity.Account;
import com.wallet.wallet.entity.AccountType;
import com.wallet.wallet.entity.Direction;
import com.wallet.wallet.entity.LedgerEntry;
import com.wallet.wallet.entity.Transaction;
import com.wallet.wallet.entity.TxType;
import com.wallet.wallet.repository.AccountRepository;
import com.wallet.wallet.repository.LedgerEntryRepository;
import com.wallet.wallet.repository.TransactionRepository;

@Service
public class LedgerService {

    private final AccountRepository accounts;
    private final TransactionRepository txRepo;
    private final LedgerEntryRepository entries;
    private final TransferLimitService limits;

        public LedgerService(AccountRepository accounts, TransactionRepository txRepo,
                         LedgerEntryRepository entries, TransferLimitService limits) {
        this.accounts = accounts;
        this.txRepo = txRepo;
        this.entries = entries;
        this.limits = limits;
    }

    /** Normal movement (transfer, top-up): not a reversal. */
    @Transactional
    public Transaction post(TxType type, Long fromId, Long toId, BigDecimal amount, String desc) {
        return post(type, fromId, toId, amount, desc, null);
    }

    /** Moves money from one account to another. Always writes a DEBIT and a CREDIT. */
    @Transactional
    public Transaction post(TxType type, Long fromId, Long toId, BigDecimal amount,
                            String desc, Long reversalOf) {
        if (amount == null || amount.signum() <= 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount must be positive");
        if (fromId.equals(toId))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot send money to yourself");

        // Lock both accounts (in id order, so two transfers can never deadlock)
        Map<Long, Account> locked = accounts.lockAllById(List.of(fromId, toId)).stream()
                .collect(Collectors.toMap(Account::getId, Function.identity()));
        Account from = locked.get(fromId);
        Account to = locked.get(toId);
        if (from == null || to == null)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found");

        // Only the SYSTEM account may go negative
        if (from.getType() != AccountType.SYSTEM && from.getBalance().compareTo(amount) < 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Insufficient funds");
        
        if (type == TxType.TRANSFER) limits.check(fromId, amount);

        Transaction tx = new Transaction();
        tx.setReference(UUID.randomUUID().toString());
        tx.setType(type);
        tx.setDescription(desc);
        tx.setReversalOf(reversalOf);
        tx = txRepo.save(tx);

        from.setBalance(from.getBalance().subtract(amount));
        to.setBalance(to.getBalance().add(amount));
        accounts.save(from);
        accounts.save(to);

        entries.save(entry(tx, from, Direction.DEBIT, amount));
        entries.save(entry(tx, to, Direction.CREDIT, amount));
        return tx;
    }

    private LedgerEntry entry(Transaction tx, Account acc, Direction dir, BigDecimal amount) {
        LedgerEntry e = new LedgerEntry();
        e.setTransactionId(tx.getId());
        e.setAccountId(acc.getId());
        e.setDirection(dir);
        e.setAmount(amount);
        e.setBalanceAfter(acc.getBalance());
        return e;
    }
}