package com.wallet.wallet.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.wallet.wallet.entity.Direction;
import com.wallet.wallet.entity.TxType;
import com.wallet.wallet.repository.LedgerEntryRepository;

@Service
public class TransferLimitService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private final LedgerEntryRepository entries;
    private final BigDecimal dailyLimit;

    public TransferLimitService(LedgerEntryRepository entries,
                                @Value("${app.daily-transfer-limit:10000}") BigDecimal dailyLimit) {
        this.entries = entries;
        this.dailyLimit = dailyLimit;
    }

    public BigDecimal remaining(Long accountId) {
        Instant startOfDay = LocalDate.now(ZONE).atStartOfDay(ZONE).toInstant();
        BigDecimal sent = entries.sumSince(accountId, TxType.TRANSFER, Direction.DEBIT, startOfDay);
        return dailyLimit.subtract(sent).max(BigDecimal.ZERO);
    }

    public void check(Long accountId, BigDecimal amount) {
        BigDecimal left = remaining(accountId);
        if (amount.compareTo(left) > 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Daily limit exceeded. You can send ₹" + left.toBigInteger() + " more today");
    }
}