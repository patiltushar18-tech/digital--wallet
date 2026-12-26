package com.wallet.wallet.service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wallet.wallet.entity.AccountType;
import com.wallet.wallet.entity.IdempotencyKey;
import com.wallet.wallet.entity.Transaction;
import com.wallet.wallet.entity.TxType;
import com.wallet.wallet.repository.AccountRepository;
import com.wallet.wallet.repository.IdempotencyKeyRepository;

@Service
public class TransferService {

    private final LedgerService ledger;
    private final AccountRepository accounts;
    private final IdempotencyKeyRepository idemRepo;
    private final ObjectMapper mapper;

    public TransferService(LedgerService ledger, AccountRepository accounts,
                           IdempotencyKeyRepository idemRepo, ObjectMapper mapper) {
        this.ledger = ledger;
        this.accounts = accounts;
        this.idemRepo = idemRepo;
        this.mapper = mapper;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Map<String, Object> transfer(Long userId, String key, Long toAccountId,
                                        BigDecimal amount, String description) {
        String hash = sha256(toAccountId + "|" + amount.stripTrailingZeros().toPlainString());

        // Same key seen before? Return the saved result, do NOT pay again.
        Optional<IdempotencyKey> existing = idemRepo.findByUserIdAndIdemKey(userId, key);
        if (existing.isPresent()) {
            IdempotencyKey rec = existing.get();
            if (!rec.getRequestHash().equals(hash))
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "This Idempotency-Key was already used for a different request");
            if (rec.getResponseBody() == null)
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Request still in progress");
            return fromJson(rec.getResponseBody());
        }

        // Reserve the key. The unique constraint blocks a concurrent duplicate.
        IdempotencyKey rec = new IdempotencyKey();
        rec.setUserId(userId);
        rec.setIdemKey(key);
        rec.setRequestHash(hash);
        idemRepo.saveAndFlush(rec);

        Long myAccountId = accounts.findIdByUserIdAndType(userId, AccountType.USER)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Wallet not found"));

        Transaction tx = ledger.post(TxType.TRANSFER, myAccountId, toAccountId, amount, description);

        Map<String, Object> response = Map.of(
            "reference", tx.getReference(),
            "amount", amount,
            "fromAccountId", myAccountId,
            "toAccountId", toAccountId,
            "status", "COMPLETED");
        rec.setResponseBody(toJson(response));   // saved in the SAME database transaction
        return response;
    }

    private String sha256(String s) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    private String toJson(Object o) {
        try { return mapper.writeValueAsString(o); }
        catch (JsonProcessingException e) { throw new IllegalStateException(e); }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> fromJson(String s) {
        try { return mapper.readValue(s, Map.class); }
        catch (JsonProcessingException e) { throw new IllegalStateException(e); }
    }
}