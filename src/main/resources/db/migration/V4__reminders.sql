ALTER TABLE notes ADD COLUMN reminder_at DATETIME(6);
ALTER TABLE notes ADD COLUMN reminder_key VARCHAR(36);
ALTER TABLE notes ADD COLUMN reminder_sent_at DATETIME(6);
ALTER TABLE notes ADD COLUMN reminder_retry_at DATETIME(6);
CREATE INDEX idx_reminder_due ON notes (trashed, reminder_sent_at, reminder_at);
