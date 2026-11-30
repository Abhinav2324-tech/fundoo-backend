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

@SpringBootTest(properties = "fundoo.admin-email=admin-alerts@example.test")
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
        String verificationCode = mail.latestCodeFor("authentication@example.com");

        mvc.perform(post("/api/auth/login").contentType("application/json").content(credentials))
                .andExpect(status().isForbidden());
        String verification = json.createObjectNode().put("email", "authentication@example.com").put("code", verificationCode).toString();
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
    void alertsAdminOnceAndThrottlesRepeatedFailedSignIns() throws Exception {
        // Exercise alerts admin once and throttles repeated failed sign ins and check the expected outcome.
        String credentials = """
                {"email":"repeated-failures@example.test","password":"wrong-password"}
                """;
        String admin = "admin-alerts@example.test";
        String subject = "Fundoo Notes security alert";

        long priorAlerts = mail.deliveries(admin, subject);
        for (int attempt = 1; attempt <= 10; attempt++) {
            mvc.perform(post("/api/auth/login").contentType("application/json").content(credentials))
                    .andExpect(status().isUnauthorized());
            assertEquals(attempt < 5 ? 0 : 1, mail.deliveries(admin, subject) - priorAlerts);
        }
        mvc.perform(post("/api/auth/login").contentType("application/json").content(credentials))
                .andExpect(status().isTooManyRequests());
        assertEquals(1, mail.deliveries(admin, subject) - priorAlerts);
    }

    @Test
    void verificationCodeStopsWorkingAfterFiveWrongGuesses() throws Exception {
        // Exercise verification code stops working after five wrong guesses and check the expected outcome.
        String email = "failed-codes@example.test";
        mvc.perform(post("/api/auth/register").contentType("application/json").content("""
                {"displayName":"Test User","email":"failed-codes@example.test","password":"a-good-test-password"}
                """)).andExpect(status().isCreated());
        long priorAlerts = mail.deliveries("admin-alerts@example.test", "Fundoo Notes security alert");
        String correct = mail.latestCodeFor(email);
        String wrong = correct.equals("111111") ? "222222" : "111111";
        String payload = json.createObjectNode().put("email", email).put("code", wrong).toString();

        for (int attempt = 0; attempt < 5; attempt++) {
            mvc.perform(post("/api/auth/verify-email").contentType("application/json").content(payload))
                    .andExpect(status().isBadRequest());
        }
        assertEquals(1, mail.deliveries("admin-alerts@example.test", "Fundoo Notes security alert")
                - priorAlerts);
        mvc.perform(post("/api/auth/verify-email").contentType("application/json")
                        .content(json.createObjectNode().put("email", email).put("code", correct).toString()))
                .andExpect(status().isBadRequest());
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
