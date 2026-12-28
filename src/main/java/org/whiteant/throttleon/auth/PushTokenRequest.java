package org.whiteant.throttleon.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PushTokenRequest(
        @NotBlank @Size(max = 200) @Pattern(regexp = "Expo(nent)?PushToken\\[[^\\[\\]]+]") String pushToken
) {
}
