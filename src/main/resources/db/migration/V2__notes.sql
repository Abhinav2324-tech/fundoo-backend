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

CREATE INDEX idx_note_owner_status ON notes (owner_id, trashed, archived, pinned, updated_at);
