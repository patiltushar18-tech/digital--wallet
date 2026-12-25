package com.wallet.wallet.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.wallet.wallet.entity.Account;
import com.wallet.wallet.entity.AccountType;

import jakarta.persistence.LockModeType;

public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByUserIdAndType(Long userId, AccountType type);

    Optional<Account> findFirstByType(AccountType type);

    // SELECT ... FOR UPDATE: other requests must wait until we finish
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.id in :ids order by a.id")
    List<Account> lockAllById(@Param("ids") Collection<Long> ids);

    @Query("select a.id from Account a where a.userId = :userId and a.type = :type")
    Optional<Long> findIdByUserIdAndType(@Param("userId") Long userId,
                                         @Param("type") AccountType type);
}