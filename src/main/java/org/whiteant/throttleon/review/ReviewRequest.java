package org.whiteant.throttleon.review;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewRequest(
        @NotNull Long revieweeId,
        @Min(1) @Max(5) int punctuality,
        @Min(1) @Max(5) int safety,
        @Min(1) @Max(5) int manner,
        @NotNull @Size(max = 50) String comment
) {
}
