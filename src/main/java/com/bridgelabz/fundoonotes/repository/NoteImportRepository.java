/*
 * Reads and writes note import jobs, staged rows, and import processing
 * outcomes.
 */
package com.bridgelabz.fundoonotes.repository;

import com.bridgelabz.fundoonotes.dto.ImportDtos.RowError;
import com.bridgelabz.fundoonotes.dto.ImportDtos.Status;
import com.bridgelabz.fundoonotes.dto.ImportDtos.View;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class NoteImportRepository {
    private static final String VIEW_FIELDS = "id, filename, job_status, imported_count, errors_json, created_at, completed_at";
    private static final TypeReference<List<RowError>> ERRORS = new TypeReference<>() {};

    public record Pending(long ownerId, byte[] workbook) {}

    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    public NoteImportRepository(JdbcTemplate jdbc, ObjectMapper json) {
        // Store the values needed by the note import repository.
        this.jdbc = jdbc;
        this.json = json;
    }

    public long create(long ownerId, String filename, byte[] workbook, Instant createdAt) {
        // Use a database connection and bind the supplied values to the statement.
        var key = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var insert = connection.prepareStatement("""
                    insert into note_imports (owner_id, filename, workbook, job_status, imported_count,
                                              errors_json, created_at)
                    values (?, ?, ?, 'PENDING', 0, '[]', ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            insert.setLong(1, ownerId);
            insert.setString(2, filename);
            insert.setBytes(3, workbook);
            insert.setTimestamp(4, Timestamp.from(createdAt));
            return insert;
        }, key);
        return Objects.requireNonNull(key.getKey()).longValue();
    }

    public Optional<View> find(long ownerId, long id) {
        // Look up the first used by this operation.
        return jdbc.query("select " + VIEW_FIELDS + " from note_imports where owner_id = ? and id = ?",
                this::view, ownerId, id).stream().findFirst();
    }

    public List<View> latest(long ownerId) {
        return jdbc.query("select " + VIEW_FIELDS + " from note_imports where owner_id = ? order by id desc limit 25",
                this::view, ownerId);
    }

    public List<Long> pendingIds() {
        // Read the identifiers of jobs waiting to be processed.
        return jdbc.queryForList("select id from note_imports where job_status = 'PENDING' order by id limit 5", Long.class);
    }

    public Optional<Pending> lockPending(long id) {
        // Select a pending import job for processing by the worker.
        return jdbc.query("""
                select owner_id, workbook from note_imports where id = ? and job_status = 'PENDING' for update
                """, (result, row) -> new Pending(result.getLong("owner_id"), result.getBytes("workbook")), id)
                .stream().findFirst();
    }

    public void finish(long id, Status status, int count, List<RowError> errors, Instant now) {
        // Write the import result and final state back to the job record.
        try {
            jdbc.update("""
                    update note_imports
                    set job_status = ?, imported_count = ?, errors_json = ?, completed_at = ?, workbook = null
                    where id = ? and job_status = 'PENDING'
                    """, status.name(), count, json.writeValueAsString(errors), Timestamp.from(now), id);
        } catch (JsonProcessingException invalid) {
            throw new IllegalStateException("Could not encode import errors", invalid);
        }
    }

    private View view(ResultSet row, int index) throws SQLException {
        // Look up the timestamp used by this operation.
        try {
            Timestamp completed = row.getTimestamp("completed_at");
            return new View(row.getLong("id"), row.getString("filename"), Status.valueOf(row.getString("job_status")),
                    row.getInt("imported_count"), json.readValue(row.getString("errors_json"), ERRORS),
                    row.getTimestamp("created_at").toInstant(), completed == null ? null : completed.toInstant());
        } catch (JsonProcessingException invalid) {
            throw new SQLException("Could not decode import errors", invalid);
        }
    }
}
