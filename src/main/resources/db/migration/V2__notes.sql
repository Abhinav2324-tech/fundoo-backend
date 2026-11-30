/*
 * Creates the note storage required by the Fundoo workspace.
 */
-- Define the columns and constraints for the notes table.
CREATE TABLE notes (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    content TEXT NOT NULL,
    color VARCHAR(7) NOT NULL,
    pinned BOOLEAN NOT NULL,
    archived BOOLEAN NOT NULL,
    trashed BOOLEAN NOT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    updated_at TIMESTAMP(6) NOT NULL,
    CONSTRAINT fk_note_owner FOREIGN KEY (owner_id) REFERENCES accounts(id)
);

-- Add the idx_note_owner_status index for the query pattern used by this feature.
CREATE INDEX idx_note_owner_status ON notes (owner_id, trashed, archived, pinned, updated_at);
