package org.whiteant.throttleon.admin;

import org.whiteant.throttleon.member.Member;
import org.whiteant.throttleon.report.Report;
import org.whiteant.throttleon.report.ReportReason;
import org.whiteant.throttleon.report.ReportTarget;

import java.util.List;

/**
 * 같은 대상에 들어온 신고를 묶은 것
 *
 * @param content     신고된 글
 * @param canTakeDown 한줄평을 숨기거나 벙을 취소할 수 있는지
 */
public record ReportedResponse(
        ReportTarget targetType,
        Long targetId,
        String content,
        Long ownerId,
        String ownerNickname,
        boolean isOwnerSuspended,
        boolean canTakeDown,
        List<Reason> reasons
) {

    public record Reason(ReportReason reason, String detail) {
    }

    static ReportedResponse of(ReportTarget targetType, Long targetId, String content, Member owner,
                               boolean canTakeDown, List<Report> reports) {
        return new ReportedResponse(targetType, targetId, content, owner.getId(), owner.getNickname(),
                owner.isSuspended(), canTakeDown,
                reports.stream().map(report -> new Reason(report.getReason(), report.getDetail())).toList());
    }
}
