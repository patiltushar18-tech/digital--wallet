package com.wallet.wallet.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.wallet.wallet.entity.LedgerEntry;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {

    Page<LedgerEntry> findByAccountIdOrderByCreatedAtDescIdDesc(Long accountId, Pageable pageable);

    List<LedgerEntry> findByTransactionId(Long transactionId);

    // balance of each account as computed from the ledger: credits minus debits
    @Query("""
           select e.accountId,
                  sum(case when e.direction = com.wallet.wallet.entity.Direction.CREDIT
                           then e.amount else -e.amount end)
           from LedgerEntry e
           group by e.accountId
           """)
    List<Object[]> computedBalances();

    // transactions whose debits and credits do not cancel out (should be none)
    @Query("""
           select e.transactionId
           from LedgerEntry e
           group by e.transactionId
           having sum(case when e.direction = com.wallet.wallet.entity.Direction.CREDIT
                           then e.amount else -e.amount end) <> 0
           """)
    List<Long> unbalancedTransactions();
}