package com.wallet.wallet.repository;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import com.wallet.wallet.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    @Modifying @Transactional
    @Query("update User u set u.failedAttempts = 0, u.lockedUntil = null where u.id = :id and u.lockedUntil <= :now")
    int clearExpiredLock(@Param("id") Long id, @Param("now") Instant now);

    // returns 0 when no attempts are left
    @Modifying @Transactional
    @Query("update User u set u.failedAttempts = u.failedAttempts + 1 where u.id = :id and u.failedAttempts < 5")
    int claimAttempt(@Param("id") Long id);

    @Modifying @Transactional
    @Query("update User u set u.lockedUntil = :until where u.id = :id and u.failedAttempts >= 5 and u.lockedUntil is null")
    int lockIfExhausted(@Param("id") Long id, @Param("until") Instant until);

    @Modifying @Transactional
    @Query("update User u set u.failedAttempts = 0, u.lockedUntil = null where u.id = :id")
    int resetAttempts(@Param("id") Long id);
}