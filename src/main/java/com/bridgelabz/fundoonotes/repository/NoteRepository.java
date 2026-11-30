/*
 * Provides persistence operations and queries for the note features
 * available in this use case.
 */
package com.bridgelabz.fundoonotes.repository;

import com.bridgelabz.fundoonotes.model.Note;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface NoteRepository extends JpaRepository<Note, Long> {
    // This signature is part of the contract implemented by the application layer.
    List<Note> findByOwnerIdAndTrashedAndArchivedOrderByPinnedDescUpdatedAtDescIdDesc(
            Long ownerId, boolean trashed, boolean archived);

    List<Note> findByOwnerIdAndTrashedTrueOrderByUpdatedAtDescIdDesc(Long ownerId);

    Optional<Note> findByIdAndOwnerId(Long id, Long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select n from Note n where n.id = :id and n.ownerId = :ownerId")
    Optional<Note> findForUpdate(Long id, Long ownerId);
}
