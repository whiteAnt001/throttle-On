package org.whiteant.throttleon.chat;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    /** 최근 것부터. 신고가 쌓였거나 보는 사람이 신고한 메시지는 뺀다. */
    @Query("""
            select m from ChatMessage m
            where m.rideId = :rideId and m.hiddenAt is null
              and (select count(p) from Report p where p.targetType = org.whiteant.throttleon.report.ReportTarget.MESSAGE
                    and p.targetId = m.id and p.resolvedAt is null) < :hideCount
              and not exists (select 1 from Report p where p.targetType = org.whiteant.throttleon.report.ReportTarget.MESSAGE
                    and p.targetId = m.id and p.reporterId = :viewerId)
            order by m.id desc
            """)
    List<ChatMessage> findVisible(Long rideId, Long viewerId, long hideCount, Limit limit);
}
