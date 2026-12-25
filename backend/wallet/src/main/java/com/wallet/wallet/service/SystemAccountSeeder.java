package com.wallet.wallet.service;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.wallet.wallet.entity.Account;
import com.wallet.wallet.entity.AccountType;
import com.wallet.wallet.repository.AccountRepository;

@Component
public class SystemAccountSeeder implements CommandLineRunner {

    private final AccountRepository accounts;

    public SystemAccountSeeder(AccountRepository accounts) {
        this.accounts = accounts;
    }

    @Override
    public void run(String... args) {
        if (accounts.findFirstByType(AccountType.SYSTEM).isEmpty()) {
            Account bank = new Account();
            bank.setUserId(null);
            bank.setType(AccountType.SYSTEM);
            accounts.save(bank);
            System.out.println("System account created with id " + bank.getId());
        }
    }
}