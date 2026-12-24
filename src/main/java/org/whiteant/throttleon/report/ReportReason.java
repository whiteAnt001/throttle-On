package org.whiteant.throttleon.report;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ReportReason {
    ABUSE("욕설이나 비방"),
    FALSE_INFO("허위 내용"),
    DANGEROUS_RIDING("위험한 운전"),
    SEXUAL_HARASSMENT("성희롱"),
    ADVERTISEMENT("광고"),
    ETC("기타");

    @JsonValue
    private final String label;
}
