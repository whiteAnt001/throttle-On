package org.whiteant.throttleon.notification;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByMemberIdOrderByIdDesc(Long memberId, Limit limit);

    /** 이 벙의 새 메시지 알림을 아직 읽지 않은 회원 */
    @Query("""
            select n.memberId from Notification n
            where n.rideId = :rideId and n.readAt is null
              and n.kind = org.whiteant.throttleon.notification.NotificationKind.CHAT
            """)
    Set<Long> findMemberIdsWithUnreadChat(Long rideId);

    @Modifying
    @Query("update Notification n set n.readAt = :now where n.memberId = :memberId and n.id <= :lastId and n.readAt is null")
    void read(Long memberId, Long lastId, LocalDateTime now);

    @Modifying
    @Query("""
            update Notification n set n.readAt = :now
            where n.memberId = :memberId and n.rideId = :rideId and n.readAt is null
              and n.kind = org.whiteant.throttleon.notification.NotificationKind.CHAT
            """)
    void readChat(Long memberId, Long rideId, LocalDateTime now);

    @Modifying
    @Query("delete from Notification n where n.memberId = :memberId")
    void deleteByMemberId(Long memberId);
}
