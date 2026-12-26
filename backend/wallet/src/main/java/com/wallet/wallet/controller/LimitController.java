package com.wallet.wallet.controller;

import java.math.BigDecimal;
import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.wallet.wallet.entity.AccountType;
import com.wallet.wallet.repository.AccountRepository;
import com.wallet.wallet.service.TransferLimitService;

@RestController
public class LimitController {

    private final AccountRepository accounts;
    private final TransferLimitService limits;

    public LimitController(AccountRepository accounts, TransferLimitService limits) {
        this.accounts = accounts;
        this.limits = limits;
    }

    @GetMapping("/api/limit")
    public Map<String, BigDecimal> limit(@AuthenticationPrincipal Long userId) {
        Long accountId = accounts.findIdByUserIdAndType(userId, AccountType.USER).orElseThrow();
        return Map.of("remaining", limits.remaining(accountId));
    }
}