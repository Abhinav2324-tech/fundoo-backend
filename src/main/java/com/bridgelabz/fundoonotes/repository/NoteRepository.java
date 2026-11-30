/*
 * Provides persistence operations and queries for the note features
 * available in this use case.
 */
package com.bridgelabz.fundoonotes.repository;

import com.bridgelabz.fundoonotes.model.Note;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.time.Instant;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface NoteRepository extends JpaRepository<Note, Long> {
    // This signature is part of the contract implemented by the application layer.
    List<Note> findByOwnerIdAndTrashedAndArchivedOrderByPinnedDescUpdatedAtDescIdDesc(
            Long ownerId, boolean trashed, boolean archived);

    List<Note> findByOwnerIdAndTrashedTrueOrderByUpdatedAtDescIdDesc(Long ownerId);

    @Query("""
            select n from Note n
            where n.ownerId = :ownerId
              and n.trashed = :trashed
              and (:archived is null or n.archived = :archived)
              and (lower(n.title) like :pattern escape '!' or lower(n.content) like :pattern escape '!')
              and (:labelId is null or exists (select label.id from n.labels label where label.id = :labelId))
            order by case when n.trashed = false and n.pinned = true then 1 else 0 end desc, n.updatedAt desc, n.id desc
            """)
    List<Note> search(Long ownerId, boolean trashed, Boolean archived, String pattern, Long labelId);

    List<Note> findByOwnerIdAndTrashedFalseAndReminderAtIsNotNullOrderByReminderAtAscIdAsc(Long ownerId);

    @Query("""
            select n from Note n
            where n.trashed = false and n.reminderSentAt is null and n.reminderAt <= :now
              and (n.reminderRetryAt is null or n.reminderRetryAt <= :now)
            order by n.reminderAt, n.id
            """)
    List<Note> findDueReminders(Instant now, Pageable limit);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select n from Note n where n.id = :noteId and n.reminderKey = :key")
    Optional<Note> findReminderForUpdate(Long noteId, String key);

    Optional<Note> findByIdAndOwnerId(Long id, Long ownerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select n from Note n where n.id = :id and n.ownerId = :ownerId")
    Optional<Note> findForUpdate(Long id, Long ownerId);
}
