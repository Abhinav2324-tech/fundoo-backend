CREATE TABLE note_imports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    filename VARCHAR(255) NOT NULL,
    job_status VARCHAR(20) NOT NULL,
    workbook MEDIUMBLOB,
    imported_count INTEGER NOT NULL,
    errors_json TEXT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    completed_at DATETIME(6),
    CONSTRAINT fk_import_owner FOREIGN KEY (owner_id) REFERENCES accounts(id)
);

CREATE INDEX idx_import_owner ON note_imports (owner_id, id);
CREATE INDEX idx_import_pending ON note_imports (job_status, id);
