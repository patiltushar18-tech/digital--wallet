package com.wallet.wallet.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.wallet.wallet.entity.Account;
import com.wallet.wallet.repository.AccountRepository;
import com.wallet.wallet.repository.LedgerEntryRepository;

@Service
public class LedgerVerificationService {

    private final AccountRepository accounts;
    private final LedgerEntryRepository entries;

    public LedgerVerificationService(AccountRepository accounts, LedgerEntryRepository entries) {
        this.accounts = accounts;
        this.entries = entries;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> verify() {
        Map<Long, BigDecimal> fromLedger = new HashMap<>();
        for (Object[] row : entries.computedBalances()) {
            fromLedger.put((Long) row[0], (BigDecimal) row[1]);
        }

        List<Account> all = accounts.findAll();
        List<Map<String, Object>> mismatches = new ArrayList<>();
        for (Account a : all) {
            BigDecimal expected = fromLedger.getOrDefault(a.getId(), BigDecimal.ZERO);
            if (a.getBalance().compareTo(expected) != 0) {
                mismatches.add(Map.of(
                        "accountId", a.getId(),
                        "storedBalance", a.getBalance(),
                        "ledgerBalance", expected,
                        "difference", a.getBalance().subtract(expected)));
            }
        }

        List<Long> unbalanced = entries.unbalancedTransactions();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("ok", mismatches.isEmpty() && unbalanced.isEmpty());
        result.put("accountsChecked", all.size());
        result.put("balanceMismatches", mismatches);
        result.put("unbalancedTransactions", unbalanced);
        return result;
    }
}