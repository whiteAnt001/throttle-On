package org.whiteant.throttleon.auth;

import jakarta.validation.constraints.NotBlank;

public record TokenRequest(@NotBlank String code, @NotBlank String verifier) {
}
