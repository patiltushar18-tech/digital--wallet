package com.wallet.wallet.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.wallet.wallet.entity.Transaction;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    boolean existsByReversalOf(Long originalId);
}