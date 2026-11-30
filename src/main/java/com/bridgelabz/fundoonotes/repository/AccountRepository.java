/*
 * Provides database access for accounts, including lookups used by the
 * authentication flow.
 */
package com.bridgelabz.fundoonotes.repository;

import com.bridgelabz.fundoonotes.model.Account;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {
    // This signature is part of the contract implemented by the application layer.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Account> findByEmail(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select a from Account a where a.id = :id")
    Optional<Account> findByIdForUpdate(Long id);
}
