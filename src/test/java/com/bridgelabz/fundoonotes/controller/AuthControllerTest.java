/*
 * Checks request delegation and retains the original authentication and recovery API scenarios.
 */
package com.bridgelabz.fundoonotes.controller;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import com.bridgelabz.fundoonotes.dto.AuthDtos.*;
import com.bridgelabz.fundoonotes.service.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthControllerTest {

    private final AuthService auth = mock(AuthService.class);

    private final TokenService tokens = mock(TokenService.class);

    private final AuthController controller = new AuthController(auth, tokens);

    @Test
    void delegatesRegistration() {
        // Forward a complete registration request to the service.
        var data = new Register("Mira", "mira@example.com", "long password");
        controller.register(data);
        verify(auth).register(data);
    }

    @Test
    void resendsVerificationForTheSubmittedEmail() {
        // Use the exact email supplied by the resend request.
        controller.resend(new EmailRequest("mira@example.com"));
        verify(auth).resendVerification("mira@example.com");
    }

    @Test
    void returnsTheActiveAccountProfile() {
        // Forward the authenticated principal identifier and return its profile.
        var user = new Profile(7L, "Mira", "mira@example.com");
        when(auth.profile(7L)).thenReturn(user);
        assertSame(user, controller.profile(7L));
    }

    @Test
    void returnsTheCreatedSession() {
        // Preserve the session response supplied by the service.
        var input = new Login("mira@example.com", "long password");
        var session = new Session("session", 60, new Profile(7L, "Mira", "mira@example.com"));
        when(auth.login(input)).thenReturn(session);
        assertSame(session, controller.login(input));
    }

    @Test
    void logsOutTheBearerCredential() {
        // Extract the request credential and hand it to the session service.
        var request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer active");
        controller.logout(request);
        verify(tokens).logout("active");
    }

    @Nested
    @SpringBootTest
    @AutoConfigureMockMvc
    @Import(TestMailSender.Configuration.class)
    class ExistingAuthApiTests {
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

    @Nested
    @SpringBootTest
    @AutoConfigureMockMvc
    @Import(TestMailSender.Configuration.class)
    class ExistingPasswordRecoveryApiTests {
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
            String verification = json.createObjectNode().put("token", mail.latestTokenFor(email)).toString();
            mvc.perform(post("/api/auth/verify-email").contentType("application/json").content(verification))
                    .andExpect(status().isNoContent());
            String session = mvc.perform(post("/api/auth/login").contentType("application/json").content(credentials))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            String authorization = "Bearer " + json.readTree(session).get("token").asText();

            String emailJson = json.createObjectNode().put("email", email).toString();
            mvc.perform(post("/api/auth/forgot-password").contentType("application/json").content(emailJson))
                    .andExpect(status().isAccepted());
            String reset = json.createObjectNode().put("token", mail.latestTokenFor(email))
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
}
