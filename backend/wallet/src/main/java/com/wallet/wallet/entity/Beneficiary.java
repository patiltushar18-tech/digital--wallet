package com.wallet.wallet.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "beneficiaries",
       uniqueConstraints = @UniqueConstraint(columnNames = {"userId", "accountId"}))
public class Beneficiary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;      // who saved it
    private Long accountId;   // who gets the money
    private String nickname;

    public Beneficiary() {}

    public Beneficiary(Long userId, Long accountId, String nickname) {
        this.userId = userId;
        this.accountId = accountId;
        this.nickname = nickname;
    }

    public Long getId() { return id; }
    public Long getAccountId() { return accountId; }
    public String getNickname() { return nickname; }
}