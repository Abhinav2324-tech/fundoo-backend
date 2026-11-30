/*
 * Provides account-scoped lookup and persistence operations for labels.
 */
package com.bridgelabz.fundoonotes.repository;

import com.bridgelabz.fundoonotes.model.Label;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface LabelRepository extends JpaRepository<Label, Long> {
    // This signature is part of the contract implemented by the application layer.
    List<Label> findByOwnerIdOrderByNameKeyAsc(Long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Label> findByOwnerIdAndId(Long ownerId, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<Label> findByOwnerIdAndIdInOrderById(Long ownerId, Collection<Long> ids);
}
