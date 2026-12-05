/*
 * Checks note routes and preserves the API integration scenarios.
 */
package com.bridgelabz.fundoonotes.controller;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.dto.NoteDtos.*;
import com.bridgelabz.fundoonotes.service.*;
import com.bridgelabz.fundoonotes.service.NoteImportWorker;
import com.bridgelabz.fundoonotes.service.NoteWorkbook;
import com.bridgelabz.fundoonotes.service.ReminderService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class NoteControllerTest {

    private final Write draft = new Write("Roadmap", "Next steps", null);

    private final NoteService service = mock(NoteService.class);

    private final NoteController controller = new NoteController(service);

    @Test
    void createsANoteForThePrincipal() {
        // Pass the signed-in account ID and write payload to the service.
        controller.create(7L, draft);
        verify(service).create(7L, draft);
    }

    @Test
    void returnsTheCreatedRepresentation() {
        // Return the same public view that creation produced.
        var view = mock(View.class);
        when(service.create(7L, draft)).thenReturn(view);
        assertSame(view, controller.create(7L, draft));
    }

    @Test
    void retrievesTheRequestedNote() {
        // Keep the account and note identifiers distinct during retrieval.
        var view = mock(View.class);
        when(service.get(7L, 44L)).thenReturn(view);
        assertSame(view, controller.get(7L, 44L));
    }

    @Test
    void updatesOnlyTheRequestedNote() {
        // Forward the account, note, and requested field values.
        controller.update(7L, 44L, draft);
        verify(service).update(7L, 44L, draft);
    }

    @Test
    void preservesMissingNoteErrors() {
        // Allow not-found errors to propagate through the MVC error mechanism.
        var missing = new ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Note not found");
        when(service.get(7L, 44L)).thenThrow(missing);
        assertSame(missing, assertThrows(ResponseStatusException.class, () -> controller.get(7L, 44L)));
    }

    @Nested
    @SpringBootTest
    @AutoConfigureMockMvc
    @Import(TestMailSender.Configuration.class)
    class ExistingNotesApiTests {
        @Autowired MockMvc mvc;
        @Autowired ObjectMapper json;
        @Autowired TestMailSender mail;
        @Autowired ReminderService reminders;
        @Autowired NoteImportWorker imports;
        @Autowired JdbcTemplate jdbc;

        @Test
        void createsReadsAndEditsNotesWithinTheOwnersAccount() throws Exception {
            // Check that the code creates reads and edits notes within the owners account.
            String owner = authorization("notes-owner@example.com");
            String other = authorization("notes-other@example.com");
            long id = create(owner, "Planning", "Draft agenda");

            mvc.perform(get("/api/notes").header("Authorization", owner))
                    .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id));
            mvc.perform(get("/api/notes").header("Authorization", other))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
            mvc.perform(get("/api/notes/" + id).header("Authorization", other))
                    .andExpect(status().isNotFound());
            mvc.perform(put("/api/notes/" + id).header("Authorization", other).contentType("application/json")
                            .content("{\"title\":\"Changed\"}")).andExpect(status().isNotFound());
            mvc.perform(put("/api/notes/" + id).header("Authorization", owner).contentType("application/json")
                            .content("{\"title\":\"Updated\",\"content\":\"Final agenda\",\"color\":\"#ffebcc\"}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Updated"))
                    .andExpect(jsonPath("$.color").value("#FFEBCC"));
            mvc.perform(get("/api/notes/" + id).header("Authorization", owner))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.content").value("Final agenda"));
            mvc.perform(post("/api/notes").header("Authorization", owner).contentType("application/json").content("{}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void pinsArchivesTrashesRestoresAndPermanentlyDeletes() throws Exception {
            // Exercise pins archives trashes restores and permanently deletes and check the expected outcome.
            String owner = authorization("notes-lifecycle@example.com");
            long first = create(owner, "First", "");
            long second = create(owner, "Second", "");

            action(first, owner, "PIN").andExpect(status().isOk()).andExpect(jsonPath("$.pinned").value(true));
            mvc.perform(get("/api/notes").header("Authorization", owner)).andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].id").value(first));
            action(first, owner, "ARCHIVE").andExpect(status().isOk())
                    .andExpect(jsonPath("$.archived").value(true)).andExpect(jsonPath("$.pinned").value(false));
            action(first, owner, "PIN").andExpect(status().isConflict());
            mvc.perform(get("/api/notes").header("Authorization", owner)).andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].id").value(second));
            mvc.perform(get("/api/notes").param("status", "ARCHIVED").header("Authorization", owner))
                    .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(first));

            action(first, owner, "TRASH").andExpect(status().isOk()).andExpect(jsonPath("$.trashed").value(true));
            mvc.perform(get("/api/notes").param("status", "TRASHED").header("Authorization", owner))
                    .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(first));
            action(first, owner, "RESTORE").andExpect(status().isOk())
                    .andExpect(jsonPath("$.archived").value(true)).andExpect(jsonPath("$.trashed").value(false));
            mvc.perform(delete("/api/notes/" + first).header("Authorization", owner)).andExpect(status().isConflict());
            action(first, owner, "TRASH").andExpect(status().isOk());
            mvc.perform(delete("/api/notes/" + first).header("Authorization", owner)).andExpect(status().isNoContent());
            mvc.perform(get("/api/notes/" + first).header("Authorization", owner)).andExpect(status().isNotFound());
        }

        private org.springframework.test.web.servlet.ResultActions action(long id, String authorization, String action)
                throws Exception {
            // Exercise action and check the expected outcome.
            String request = json.createObjectNode().put("action", action).toString();
            return mvc.perform(patch("/api/notes/" + id + "/state").header("Authorization", authorization)
                    .contentType("application/json").content(request));
        }

        @Test
        void managesLabelsAndRestrictsAssignmentsToTheirOwner() throws Exception {
            // Exercise manages labels and restricts assignments to their owner and check the expected outcome.
            String owner = authorization("labels-owner@example.com");
            String other = authorization("labels-other@example.com");
            long noteId = create(owner, "Labeled note", "");
            String labelJson = "{\"name\":\"Ideas\"}";
            String labelResponse = mvc.perform(post("/api/labels").header("Authorization", owner)
                            .contentType("application/json").content(labelJson))
                    .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
            long labelId = json.readTree(labelResponse).get("id").asLong();

            mvc.perform(post("/api/labels").header("Authorization", owner).contentType("application/json")
                            .content("{\"name\":\"ideas\"}")).andExpect(status().isConflict());
            mvc.perform(get("/api/labels").header("Authorization", other))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));

            String assignment = "{\"labelIds\":[" + labelId + "]}";
            long otherNote = create(other, "Another note", "");
            mvc.perform(put("/api/notes/" + otherNote + "/labels").header("Authorization", other)
                            .contentType("application/json").content(assignment)).andExpect(status().isNotFound());
            mvc.perform(put("/api/notes/" + noteId + "/labels").header("Authorization", owner)
                            .contentType("application/json").content(assignment))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.labels[0].id").value(labelId));
            mvc.perform(put("/api/labels/" + labelId).header("Authorization", owner)
                            .contentType("application/json").content("{\"name\":\"Projects\"}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Projects"));
            mvc.perform(get("/api/notes/" + noteId).header("Authorization", owner))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.labels[0].name").value("Projects"));
            mvc.perform(delete("/api/labels/" + labelId).header("Authorization", owner)).andExpect(status().isNoContent());
            mvc.perform(get("/api/notes/" + noteId).header("Authorization", owner))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.labels.length()").value(0));
        }

        @Test
        void searchesLiteralTextAndCombinesOwnerStatusAndLabelFilters() throws Exception {
            // Exercise searches literal text and combines owner status and label filters and check the expected outcome.
            String owner = authorization("search-owner@example.com");
            String other = authorization("search-other@example.com");
            long match = create(owner, "October", "Save 100%_off this week");
            create(owner, "November", "Save 1000 off soon");
            create(other, "October", "Save 100%_off this week");
            String label = mvc.perform(post("/api/labels").header("Authorization", owner)
                            .contentType("application/json").content("{\"name\":\"Offers\"}"))
                    .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
            long labelId = json.readTree(label).get("id").asLong();
            mvc.perform(put("/api/notes/" + match + "/labels").header("Authorization", owner)
                            .contentType("application/json").content("{\"labelIds\":[" + labelId + "]}"))
                    .andExpect(status().isOk());

            mvc.perform(get("/api/notes").header("Authorization", owner).param("q", "100%_OFF"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].id").value(match));
            mvc.perform(get("/api/notes").header("Authorization", owner).param("labelId", Long.toString(labelId)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
            action(match, owner, "ARCHIVE").andExpect(status().isOk());
            mvc.perform(get("/api/notes").header("Authorization", owner).param("q", "october"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
            mvc.perform(get("/api/notes").header("Authorization", owner).param("q", "october")
                            .param("status", "ARCHIVED").param("labelId", Long.toString(labelId)))
                    .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(match));
        }

        @Test
        void schedulesDeliversOnceAndClearsReminder() throws Exception {
            // Exercise schedules delivers once and clears reminder and check the expected outcome.
            String email = "reminder-owner@example.com";
            String owner = authorization(email);
            String other = authorization("reminder-other@example.com");
            long id = create(owner, "Call the office", "");
            String path = "/api/notes/" + id + "/reminder";
            String request = json.createObjectNode().put("at", Instant.now().plusSeconds(7200).toString()).toString();
            mvc.perform(put(path).header("Authorization", other).contentType("application/json").content(request))
                    .andExpect(status().isNotFound());
            mvc.perform(put(path).header("Authorization", owner).contentType("application/json")
                            .content("{\"at\":\"2000-01-01T00:00:00Z\"}")).andExpect(status().isBadRequest());
            mvc.perform(put(path).header("Authorization", owner).contentType("application/json").content(request))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.reminderAt").exists());
            mvc.perform(get("/api/notes/reminders").header("Authorization", owner))
                    .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id));

            var overdueInUtc = LocalDateTime.ofInstant(Instant.now().minusSeconds(300), ZoneOffset.UTC);
            jdbc.update("update notes set reminder_at = ? where id = ?", overdueInUtc, id);
            var due = reminders.due().stream().filter(reminder -> reminder.noteId().equals(id)).findFirst().orElseThrow();
            reminders.deliver(due.noteId(), due.key());
            reminders.deliver(due.noteId(), due.key());
            org.junit.jupiter.api.Assertions.assertEquals(1, mail.deliveries(email, "Fundoo Notes reminder"));

            mvc.perform(get("/api/notes/reminders").header("Authorization", owner))
                    .andExpect(status().isOk()).andExpect(jsonPath("$[0].reminderSentAt").exists());
            mvc.perform(delete(path).header("Authorization", owner)).andExpect(status().isOk());
            mvc.perform(get("/api/notes/reminders").header("Authorization", owner))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        }

        @Test
        void importsValidRowsAndReportsWorkbookErrorsPrivately() throws Exception {
            // Exercise imports valid rows and reports workbook errors privately and check the expected outcome.
            String owner = authorization("import-owner@example.com");
            String other = authorization("import-other@example.com");
            byte[] template = mvc.perform(get("/api/imports/template").header("Authorization", owner))
                    .andExpect(status().isOk()).andExpect(content().contentType(NoteWorkbook.CONTENT_TYPE))
                    .andReturn().getResponse().getContentAsByteArray();

            byte[] upload;
            // Scope the input resources to this operation so they are closed afterward.
            try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(template));
                 var output = new ByteArrayOutputStream()) {
                var sheet = workbook.getSheetAt(0);
                var valid = sheet.createRow(1);
                valid.createCell(0).setCellValue("Imported idea");
                valid.createCell(1).setCellValue("A good row");
                valid.createCell(2).setCellValue("#FFF3CC");
                var invalid = sheet.createRow(2);
                invalid.createCell(0).setCellValue("Bad row");
                invalid.createCell(2).setCellValue("orange");
                workbook.write(output);
                upload = output.toByteArray();
            }
            var file = new MockMultipartFile("file", "notes.xlsx", NoteWorkbook.CONTENT_TYPE, upload);
            String queued = mvc.perform(multipart("/api/imports").file(file).header("Authorization", owner))
                    .andExpect(status().isAccepted()).andExpect(jsonPath("$.status").value("PENDING"))
                    .andReturn().getResponse().getContentAsString();
            long id = json.readTree(queued).get("id").asLong();

            imports.processPending();
            mvc.perform(get("/api/imports/" + id).header("Authorization", owner))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"))
                    .andExpect(jsonPath("$.importedCount").value(1)).andExpect(jsonPath("$.errors[0].row").value(3));
            mvc.perform(get("/api/imports/" + id).header("Authorization", other)).andExpect(status().isNotFound());
            mvc.perform(get("/api/notes").header("Authorization", owner))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].title").value("Imported idea"));
        }

        private long create(String authorization, String title, String content) throws Exception {
            // Exercise create and check the expected outcome.
            String request = json.createObjectNode().put("title", title).put("content", content).toString();
            String response = mvc.perform(post("/api/notes").header("Authorization", authorization)
                            .contentType("application/json").content(request))
                    .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
            return json.readTree(response).get("id").asLong();
        }

        private String authorization(String email) throws Exception {
            // Exercise authorization and check the expected outcome.
            var credentials = json.createObjectNode().put("email", email).put("password", "a-long-test-password");
            String registration = credentials.deepCopy().put("displayName", "Notes Test").toString();
            mvc.perform(post("/api/auth/register").contentType("application/json").content(registration))
                    .andExpect(status().isCreated());
            String verification = json.createObjectNode().put("email", email).put("code", mail.latestCodeFor(email)).toString();
            mvc.perform(post("/api/auth/verify-email").contentType("application/json").content(verification))
                    .andExpect(status().isNoContent());
            String response = mvc.perform(post("/api/auth/login").contentType("application/json")
                            .content(credentials.toString()))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            return "Bearer " + json.readTree(response).get("token").asText();
        }
    }
}
