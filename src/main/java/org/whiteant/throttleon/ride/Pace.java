package org.whiteant.throttleon.ride;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Pace {
    SLOW("천천히"),
    NORMAL("보통"),
    FAST("빠르게");

    @JsonValue
    private final String label;
}
