/*
 * Checks the validation problem sent back for rejected form fields.
 */
package com.bridgelabz.fundoonotes.exception;

import com.bridgelabz.fundoonotes.FundooNotesApplicationTest.TestMailSender;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.validation.FieldError;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ApiExceptionHandlerTest {

    private org.springframework.http.ProblemDetail problem(List<FieldError> errors) {
        // Feed the handler a binding result equivalent to an invalid request.
        var failure = mock(org.springframework.web.bind.MethodArgumentNotValidException.class);
        var binding = mock(org.springframework.validation.BindingResult.class);
        when(failure.getBindingResult()).thenReturn(binding);
        when(binding.getFieldErrors()).thenReturn(errors);
        return new ApiExceptionHandler().validation(failure);
    }

    private static FieldError error(String field, String message) {
        return new FieldError("input", field, message);
    }

    @Test
    void returnsBadRequest() {
        // Map invalid request fields to HTTP 400.
        assertEquals(400, problem(List.of()).getStatus());
    }

    @Test
    void suppliesAnActionableDetail() {
        // Explain that the highlighted fields need attention.
        assertEquals("Check the highlighted fields.", problem(List.of()).getDetail());
    }

    @Test
    void includesTheInvalidFieldAndMessage() {
        // Give field-specific feedback to the frontend.
        assertEquals(Map.of("email", "Invalid email"), problem(List.of(error("email", "Invalid email"))).getProperties().get("fields"));
    }

    @Test
    void keepsTheFirstErrorPerField() {
        // When two constraints fail, keep the first mapped hint.
        assertEquals(Map.of("email", "Required"), problem(List.of(error("email", "Required"), error("email", "Invalid"))).getProperties().get("fields"));
    }

    @Test
    void keepsErrorsForDifferentFields() {
        // Retain messages for both invalid fields independently.
        assertEquals(Map.of("name", "Required", "email", "Invalid"), problem(List.of(error("name", "Required"), error("email", "Invalid"))).getProperties().get("fields"));
    }
}
