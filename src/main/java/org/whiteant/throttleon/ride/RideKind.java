package org.whiteant.throttleon.ride;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum RideKind {
    CAFE("카페"),
    NIGHT_VIEW("야경"),
    WINDING("와인딩"),
    FOOD("맛집");

    @JsonValue
    private final String label;
}
