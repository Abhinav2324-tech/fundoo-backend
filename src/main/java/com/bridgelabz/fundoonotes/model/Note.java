/*
 * Represents a saved Fundoo note and the metadata maintained by this use
 * case.
 */
package com.bridgelabz.fundoonotes.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import org.hibernate.annotations.BatchSize;

@Entity
@Table(name = "notes")
public class Note {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long ownerId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    @Column(nullable = false, length = 7)
    private String color;

    @Column(nullable = false)
    private boolean pinned;

    @Column(nullable = false)
    private boolean archived;

    @Column(nullable = false)
    private boolean trashed;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    private Instant reminderAt;

    @Column(length = 36)
    private String reminderKey;

    private Instant reminderSentAt;

    private Instant reminderRetryAt;

    @ManyToMany
    @JoinTable(name = "note_label_assignments", joinColumns = @JoinColumn(name = "note_id"),
            inverseJoinColumns = @JoinColumn(name = "label_id"))
    @BatchSize(size = 32)
    private Set<Label> labels = new HashSet<>();

    protected Note() {
    }

    public Note(Long ownerId, String title, String content, String color, Instant now) {
        // Store the values needed by the note.
        this.ownerId = ownerId;
        this.createdAt = now;
        edit(title, content, color, now);
    }

    public void edit(String title, String content, String color, Instant now) {
        this.title = title;
        this.content = content;
        this.color = color;
        touch(now);
    }

    public void changePinned(boolean pinned, Instant now) {
        if (this.pinned != pinned) {
            this.pinned = pinned;
            touch(now);
        }
    }

    public void changeArchived(boolean archived, Instant now) {
        if (this.archived != archived) {
            this.archived = archived;
            if (archived) {
                pinned = false;
            }
            touch(now);
        }
    }

    public void changeTrashed(boolean trashed, Instant now) {
        if (this.trashed != trashed) {
            this.trashed = trashed;
            touch(now);
        }
    }

    public void assignLabels(Collection<Label> assigned, Instant now) {
        // Update the associations for the set of labels supplied to the note.
        labels.retainAll(assigned);
        labels.addAll(assigned);
        touch(now);
    }

    public Set<Label> getLabels() {
        return labels;
    }

    public void scheduleReminder(Instant when, String key, Instant now) {
        // Store the proposed reminder information on this note.
        reminderAt = when;
        reminderKey = key;
        reminderSentAt = null;
        reminderRetryAt = null;
        touch(now);
    }

    public boolean isReminderDue(Instant now) {
        // Compare the reminder state and time with the current time supplied by the caller.
        return !trashed && reminderAt != null && reminderSentAt == null && !reminderAt.isAfter(now)
                && (reminderRetryAt == null || !reminderRetryAt.isAfter(now));
    }

    public void markReminderSent(Instant now) {
        reminderSentAt = now;
        reminderRetryAt = null;
    }

    public void deferReminder(Instant retryAt) {
        reminderRetryAt = retryAt;
    }

    public Instant getReminderAt() { return reminderAt; }
    public Instant getReminderSentAt() { return reminderSentAt; }
    public String getReminderKey() { return reminderKey; }

    private void touch(Instant now) {
        updatedAt = now;
    }

    public Long getId() { return id; }
    public Long getOwnerId() { return ownerId; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public String getColor() { return color; }
    public boolean isPinned() { return pinned; }
    public boolean isArchived() { return archived; }
    public boolean isTrashed() { return trashed; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
