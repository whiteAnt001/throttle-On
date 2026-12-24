package org.whiteant.throttleon.ride;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CcLimit {
    ANY("cc 무관"),
    OVER_125("125cc 이상"),
    OVER_300("300cc 이상");

    @JsonValue
    private final String label;
}
