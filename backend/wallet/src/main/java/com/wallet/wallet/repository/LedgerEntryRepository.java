package com.wallet.wallet.repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.wallet.wallet.entity.Direction;
import com.wallet.wallet.entity.LedgerEntry;
import com.wallet.wallet.entity.TxType;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long> {

    Page<LedgerEntry> findByAccountIdOrderByCreatedAtDescIdDesc(Long accountId, Pageable pageable);

    List<LedgerEntry> findByTransactionId(Long transactionId);

    @Query("""
           select e.accountId,
                  sum(case when e.direction = com.wallet.wallet.entity.Direction.CREDIT
                           then e.amount else -e.amount end)
           from LedgerEntry e
           group by e.accountId
           """)
    List<Object[]> computedBalances();

    @Query("""
           select e.transactionId
           from LedgerEntry e
           group by e.transactionId
           having sum(case when e.direction = com.wallet.wallet.entity.Direction.CREDIT
                           then e.amount else -e.amount end) <> 0
           """)
    List<Long> unbalancedTransactions();

    @Query("""
           select coalesce(sum(e.amount), 0)
           from LedgerEntry e, Transaction t
           where t.id = e.transactionId and t.type = :type and e.direction = :direction
             and e.accountId = :accountId and e.createdAt >= :since
           """)
    BigDecimal sumSince(@Param("accountId") Long accountId, @Param("type") TxType type,
                        @Param("direction") Direction direction, @Param("since") Instant since);
}