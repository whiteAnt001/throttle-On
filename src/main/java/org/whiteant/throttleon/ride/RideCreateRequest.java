package org.whiteant.throttleon.ride;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;

public record RideCreateRequest(
        @NotNull RideKind kind,
        @NotNull Region region,
        @NotNull LocalTime departureTime,
        @NotBlank @Size(max = 30) String destination,
        @NotBlank @Size(max = 30) String meetingPoint,
        @NotNull CcLimit cc,
        @NotNull Pace pace,
        @Min(2) @Max(10) int capacity,
        @NotNull @Size(max = 100) String comment
) {
}
