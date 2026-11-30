/*
 * Defines the request and response shapes used by the Fundoo account and
 * authentication endpoints.
 */
package com.bridgelabz.fundoonotes.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {
    }

    // The record components define the values carried together by this type.
    public record Register(
            @NotBlank @Size(max = 100) String displayName,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 12, max = 72) String password) {}

    public record Login(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 72) String password) {}

    public record EmailRequest(@NotBlank @Email @Size(max = 254) String email) {}

    public record VerificationRequest(
            @Email @Size(max = 254) String email,
            @jakarta.validation.constraints.Pattern(regexp = "[0-9]{6}") String code,
            @Size(max = 128) String token) {}

    public record ResetPassword(
            @Email @Size(max = 254) String email,
            @jakarta.validation.constraints.Pattern(regexp = "[0-9]{6}") String code,
            @Size(max = 128) String token,
            @NotBlank @Size(min = 12, max = 72) String password) {}

    public record Profile(Long id, String displayName, String email) {}

    public record Session(String token, long expiresIn, Profile user) {}
}
