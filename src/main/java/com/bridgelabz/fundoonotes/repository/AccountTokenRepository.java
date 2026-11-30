/*
 * Provides persistence operations for account tokens and their associated
 * session or recovery records.
 */
package com.bridgelabz.fundoonotes.repository;

import com.bridgelabz.fundoonotes.model.AccountToken;
import com.bridgelabz.fundoonotes.model.AccountToken.Purpose;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.time.Instant;
import java.util.Optional;

public interface AccountTokenRepository extends JpaRepository<AccountToken, String> {
    // This signature is part of the contract implemented by the application layer.
    @Query("select t.account.id from AccountToken t where t.digest = :digest and t.purpose = :purpose and t.expiresAt > :now")
    Optional<Long> findActiveOwner(String digest, Purpose purpose, Instant now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AccountToken> findByDigestAndPurposeAndExpiresAtAfter(String digest, Purpose purpose, Instant now);

    @Modifying
    @Query("delete from AccountToken t where t.digest = :digest and t.purpose = :purpose")
    void revoke(String digest, Purpose purpose);

    @Modifying(flushAutomatically = true)
    @Query("delete from AccountToken t where t.account.id = :accountId and t.purpose in :purposes")
    void revokeForAccount(Long accountId, java.util.Collection<Purpose> purposes);
}
