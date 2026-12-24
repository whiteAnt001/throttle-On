package org.whiteant.throttleon.admin;

import jakarta.validation.constraints.NotNull;
import org.whiteant.throttleon.report.ReportTarget;

public record ResolveRequest(
        @NotNull ReportTarget targetType,
        @NotNull Long targetId,
        @NotNull AdminAction action
) {
}
