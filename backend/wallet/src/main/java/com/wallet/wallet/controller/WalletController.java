package com.wallet.wallet.controller;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.wallet.wallet.controller.WalletController.HistoryItem;
import com.wallet.wallet.entity.Account;
import com.wallet.wallet.entity.AccountType;
import com.wallet.wallet.entity.LedgerEntry;
import com.wallet.wallet.entity.Transaction;
import com.wallet.wallet.entity.TxType;
import com.wallet.wallet.repository.AccountRepository;
import com.wallet.wallet.repository.LedgerEntryRepository;
import com.wallet.wallet.repository.TransactionRepository;
import com.wallet.wallet.service.LedgerService;
import com.wallet.wallet.service.ReversalService;
import com.wallet.wallet.service.TransferService;

@RestController
@RequestMapping("/api")
public class WalletController {

    private final AccountRepository accounts;
    private final LedgerService ledger;
    private final LedgerEntryRepository entries;
    private final TransactionRepository txRepo;
    private final TransferService transfers;
    private final ReversalService reversals;

    public WalletController(AccountRepository accounts, LedgerService ledger,
                        LedgerEntryRepository entries, TransactionRepository txRepo,
                        TransferService transfers, ReversalService reversals) {
    this.accounts = accounts;
    this.ledger = ledger;
    this.entries = entries;
    this.txRepo = txRepo;
    this.transfers = transfers;
    this.reversals = reversals;      // <- this line stores it
}

    @GetMapping("/wallet")
    public Account wallet(@AuthenticationPrincipal Long userId) {
        return accounts.findByUserIdAndType(userId, AccountType.USER)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet not found"));
    }

    // DEMO: money comes from the SYSTEM (bank) account, through the ledger
    @PostMapping("/topup")
    public Account topUp(@AuthenticationPrincipal Long userId, @RequestParam BigDecimal amount) {
        Account mine = wallet(userId);
        Account bank = accounts.findFirstByType(AccountType.SYSTEM)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "System account missing"));
        ledger.post(TxType.TOPUP, bank.getId(), mine.getId(), amount, "Top-up");
        return wallet(userId);
    }

    public record TransferRequest(Long toAccountId, BigDecimal amount, String description) {}

    @PostMapping("/transfers")
    public Map<String, Object> transfer(@AuthenticationPrincipal Long userId,
                                        @RequestHeader("Idempotency-Key") String key,
                                        @RequestBody TransferRequest req) {
        if (req.toAccountId() == null || req.amount() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "toAccountId and amount are required");
        return transfers.transfer(userId, key, req.toAccountId(), req.amount(), req.description());
    }

    public record HistoryItem(Long id, Long transactionId, String direction, BigDecimal amount,
                              BigDecimal balanceAfter, Instant createdAt, String type,
                              String description, Long counterpartyAccountId, boolean refunded) {}

    // Transaction history (newest first), with type and the other account
        @GetMapping("/transactions")
    public Page<HistoryItem> history(@AuthenticationPrincipal Long userId,
                                     @RequestParam(defaultValue = "0") int page) {
        Account mine = wallet(userId);
        return entries.findByAccountIdOrderByCreatedAtDescIdDesc(mine.getId(), PageRequest.of(page, 20))
                .map(e -> {
                    Transaction tx = txRepo.findById(e.getTransactionId()).orElse(null);
                    Long other = entries.findByTransactionId(e.getTransactionId()).stream()
                            .filter(x -> !x.getAccountId().equals(e.getAccountId()))
                            .map(LedgerEntry::getAccountId)
                            .findFirst().orElse(null);
                    boolean refunded = tx != null && txRepo.existsByReversalOf(tx.getId());
                    return new HistoryItem(e.getId(), e.getTransactionId(), e.getDirection().name(),
                            e.getAmount(), e.getBalanceAfter(), e.getCreatedAt(),
                            tx == null ? null : tx.getType().name(),
                            tx == null ? null : tx.getDescription(),
                            other, refunded);
                });
    }

    @PostMapping("/transactions/{id}/refund")
    public Map<String, Object> refund(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return reversals.reverse(userId, id);

    }
}