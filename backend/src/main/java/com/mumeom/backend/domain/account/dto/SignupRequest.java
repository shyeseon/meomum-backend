package com.mumeom.backend.domain.account.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SignupRequest(
        @Email @NotBlank String email,
        @NotBlank @Size(min = 8, max = 64) String password,
        @NotBlank @Size(max = 50) String nickname,
        @NotEmpty @Valid List<ConsentInput> consents
) {
    public record ConsentInput(
            @NotBlank String consentType,
            @NotBlank String policyVersion,
            boolean agreed
    ) {
    }
}
