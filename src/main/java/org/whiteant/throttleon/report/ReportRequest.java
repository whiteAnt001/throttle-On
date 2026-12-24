package org.whiteant.throttleon.report;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReportRequest(
        @NotNull ReportTarget targetType,
        @NotNull Long targetId,
        @NotNull ReportReason reason,
        @NotNull @Size(max = 200) String detail
) {
}
