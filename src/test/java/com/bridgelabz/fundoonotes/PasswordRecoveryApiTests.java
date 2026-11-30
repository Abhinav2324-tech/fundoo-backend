/*
 * Exercises password recovery API behavior and checks the expected results
 * for the cases in this use case.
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
class PasswordRecoveryApiTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired TestMailSender mail;

    @Test
    void resetsPasswordOnceAndRevokesPreviousSessions() throws Exception {
        // Exercise resets password once and revokes previous sessions and check the expected outcome.
        String email = "recovery@example.com";
        String password = "the-original-password";
        String newPassword = "a-different-password";
        String credentials = json.createObjectNode().put("email", email).put("password", password).toString();
        String registration = json.createObjectNode().put("email", email).put("password", password)
                .put("displayName", "Recovery Test").toString();

        mvc.perform(post("/api/auth/register").contentType("application/json").content(registration))
                .andExpect(status().isCreated());
        String verification = json.createObjectNode().put("email", email).put("code", mail.latestCodeFor(email)).toString();
        mvc.perform(post("/api/auth/verify-email").contentType("application/json").content(verification))
                .andExpect(status().isNoContent());
        String session = mvc.perform(post("/api/auth/login").contentType("application/json").content(credentials))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String authorization = "Bearer " + json.readTree(session).get("token").asText();

        String emailJson = json.createObjectNode().put("email", email).toString();
        mvc.perform(post("/api/auth/forgot-password").contentType("application/json").content(emailJson))
                .andExpect(status().isAccepted());
        String reset = json.createObjectNode().put("email", email).put("code", mail.latestCodeFor(email))
                .put("password", newPassword).toString();
        mvc.perform(post("/api/auth/reset-password").contentType("application/json").content(reset))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/auth/reset-password").contentType("application/json").content(reset))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/auth/me").header("Authorization", authorization))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType("application/json").content(credentials))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType("application/json")
                        .content(json.createObjectNode().put("email", email).put("password", newPassword).toString()))
                .andExpect(status().isOk());
    }
}
