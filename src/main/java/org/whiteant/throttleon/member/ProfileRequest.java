package org.whiteant.throttleon.member;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProfileRequest(
        @NotBlank @Size(max = 12) String nickname,
        @NotBlank @Size(max = 30) String bike,
        @Size(max = 60) String intro
) {
}
