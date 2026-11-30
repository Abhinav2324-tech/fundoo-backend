/*
 * Exercises auth API behavior and checks the expected results for the cases
 * in this use case.
 */
package com.bridgelabz.fundoonotes;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.context.annotation.Import;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestMailSender.Configuration.class)
class AuthApiTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired TestMailSender mail;

    @Test
    void allowsBothLocalFrontendOriginsAndRejectsOtherOrigins() throws Exception {
        // Exercise allows both local frontend origins and rejects other origins and check the expected outcome.
        for (String origin : java.util.List.of("http://localhost:5173", "http://127.0.0.1:5173")) {
            mvc.perform(options("/api/auth/register").header("Origin", origin)
                            .header("Access-Control-Request-Method", "POST"))
                    .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin", origin));
        }
        mvc.perform(options("/api/auth/register").header("Origin", "https://other.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }

    @Test
    void verifiesEmailBeforeLoginAndRevokesSessionOnLogout() throws Exception {
        // Exercise verifies email before login and revokes session on logout and check the expected outcome.
        String credentials = """
                {"email":"authentication@example.com","password":"a-good-test-password"}
                """;

        mvc.perform(post("/api/auth/register").contentType("application/json").content("""
                {"displayName":"Test User","email":"Authentication@Example.com","password":"a-good-test-password"}
                """)).andExpect(status().isCreated());
        String verificationToken = mail.latestTokenFor("authentication@example.com");

        mvc.perform(post("/api/auth/login").contentType("application/json").content(credentials))
                .andExpect(status().isForbidden());
        String verification = json.createObjectNode().put("token", verificationToken).toString();
        mvc.perform(post("/api/auth/verify-email").contentType("application/json").content(verification))
                .andExpect(status().isNoContent());
        mvc.perform(post("/api/auth/verify-email").contentType("application/json").content(verification))
                .andExpect(status().isBadRequest());

        String response = mvc.perform(post("/api/auth/login").contentType("application/json").content(credentials))
                .andExpect(status().isOk())
                .andExpect(header().exists("Cache-Control"))
                .andReturn().getResponse().getContentAsString();
        JsonNode session = json.readTree(response);
        assertEquals("Test User", session.at("/user/displayName").asText());
        String authorization = "Bearer " + session.get("token").asText();
        mvc.perform(get("/api/auth/me").header("Authorization", authorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value("authentication@example.com"));
        mvc.perform(post("/api/auth/logout").header("Authorization", authorization))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").header("Authorization", authorization))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void returnsValidationFieldsAndRejectsAnonymousRequests() throws Exception {
        // Check that the code returns validation fields and rejects anonymous requests.
        mvc.perform(post("/api/auth/register").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.email").exists());
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"));
    }
}
