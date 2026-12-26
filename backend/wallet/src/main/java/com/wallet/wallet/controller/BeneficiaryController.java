package com.wallet.wallet.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.wallet.wallet.entity.Account;
import com.wallet.wallet.entity.AccountType;
import com.wallet.wallet.entity.Beneficiary;
import com.wallet.wallet.repository.AccountRepository;
import com.wallet.wallet.repository.BeneficiaryRepository;

@RestController
@RequestMapping("/api/beneficiaries")
public class BeneficiaryController {

    private final BeneficiaryRepository beneficiaries;
    private final AccountRepository accounts;

    public BeneficiaryController(BeneficiaryRepository beneficiaries, AccountRepository accounts) {
        this.beneficiaries = beneficiaries;
        this.accounts = accounts;
    }

    public record NewBeneficiary(Long accountId, String nickname) {}

    @GetMapping
    public List<Beneficiary> list(@AuthenticationPrincipal Long userId) {
        return beneficiaries.findByUserIdOrderByNickname(userId);
    }

    @PostMapping
    public Beneficiary add(@AuthenticationPrincipal Long userId, @RequestBody NewBeneficiary req) {
        if (req.accountId() == null || req.nickname() == null || req.nickname().isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Account ID and nickname are required");

        Account target = accounts.findById(req.accountId())
                .filter(a -> a.getType() == AccountType.USER)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
        if (target.getUserId().equals(userId))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot add yourself");
        if (beneficiaries.existsByUserIdAndAccountId(userId, target.getId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already saved");

        return beneficiaries.save(new Beneficiary(userId, target.getId(), req.nickname().trim()));
    }

    @DeleteMapping("/{id}")
    public void delete(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        Beneficiary b = beneficiaries.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found"));
        beneficiaries.delete(b);
    }
}