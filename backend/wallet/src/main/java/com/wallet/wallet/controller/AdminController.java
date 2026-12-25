package com.wallet.wallet.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.wallet.wallet.service.LedgerVerificationService;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final LedgerVerificationService verifier;

    public AdminController(LedgerVerificationService verifier) {
        this.verifier = verifier;
    }

    @GetMapping("/verify-ledger")
    public Map<String, Object> verifyLedger() {
        return verifier.verify();
    }
}