/*
 * Adds the data needed to persist note reminder scheduling.
 */
-- Extend the existing notes table for this migration.
ALTER TABLE notes ADD COLUMN reminder_at DATETIME(6);
-- Extend the existing notes table for this migration.
ALTER TABLE notes ADD COLUMN reminder_key VARCHAR(36);
-- Extend the existing notes table for this migration.
ALTER TABLE notes ADD COLUMN reminder_sent_at DATETIME(6);
-- Extend the existing notes table for this migration.
ALTER TABLE notes ADD COLUMN reminder_retry_at DATETIME(6);
-- Add the idx_reminder_due index for the query pattern used by this feature.
CREATE INDEX idx_reminder_due ON notes (trashed, reminder_sent_at, reminder_at);
