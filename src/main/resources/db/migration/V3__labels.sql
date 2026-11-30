/*
 * Creates tables and relationships needed to store note labels.
 */
-- Define the columns and constraints for the note_labels table.
CREATE TABLE note_labels (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    name VARCHAR(60) NOT NULL,
    name_key VARCHAR(180) NOT NULL,
    CONSTRAINT fk_label_owner FOREIGN KEY (owner_id) REFERENCES accounts(id),
    CONSTRAINT uq_label_owner_name UNIQUE (owner_id, name_key)
);

-- Define the columns and constraints for the note_label_assignments table.
CREATE TABLE note_label_assignments (
    note_id BIGINT NOT NULL,
    label_id BIGINT NOT NULL,
    PRIMARY KEY (note_id, label_id),
    CONSTRAINT fk_assignment_note FOREIGN KEY (note_id) REFERENCES notes(id) ON DELETE CASCADE,
    CONSTRAINT fk_assignment_label FOREIGN KEY (label_id) REFERENCES note_labels(id) ON DELETE CASCADE
);

-- Add the idx_label_assignment index for the query pattern used by this feature.
CREATE INDEX idx_label_assignment ON note_label_assignments (label_id, note_id);
