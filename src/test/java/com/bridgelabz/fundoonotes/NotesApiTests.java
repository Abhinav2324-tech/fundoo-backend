/*
 * Exercises notes API behavior and checks the expected results for the cases
 * in this use case.
 */
package com.bridgelabz.fundoonotes;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestMailSender.Configuration.class)
class NotesApiTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired TestMailSender mail;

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
        String verification = json.createObjectNode().put("token", mail.latestTokenFor(email)).toString();
        mvc.perform(post("/api/auth/verify-email").contentType("application/json").content(verification))
                .andExpect(status().isNoContent());
        String response = mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content(credentials.toString()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(response).get("token").asText();
    }
}
