package com.companion.server.oauth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record OAuthCompleteRegistrationRequest(
        @NotBlank String state,
        @NotBlank @Email String email,
        @NotBlank @Pattern(regexp = "\\d{6}") String emailCode,
        @NotBlank @Pattern(regexp = "^1[3-9]\\d{9}$") String phoneNumber,
        @NotBlank @Pattern(regexp = "\\d{6}") String phoneCode) {}
