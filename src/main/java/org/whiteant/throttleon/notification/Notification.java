package org.whiteant.throttleon.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 한 회원에게 온 알림. 탈퇴한 사람의 흔적이 남지 않도록 다른 회원의 닉네임이나 대화 내용은 넣지 않는다. */
@Entity
@Getter
@Table(indexes = @Index(columnList = "member_id"))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long memberId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(30)")
    private NotificationKind kind;

    @Column(nullable = false)
    private Long rideId;

    /** 벙의 목적지 */
    @Column(nullable = false, length = 30)
    private String title;

    @Column(nullable = false, length = 100)
    private String text;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    /** 아직 읽지 않았으면 null */
    private LocalDateTime readAt;

    Notification(Long memberId, NotificationKind kind, Long rideId, String title, String text,
                 LocalDateTime createdAt) {
        this.memberId = memberId;
        this.kind = kind;
        this.rideId = rideId;
        this.title = title;
        this.text = text;
        this.createdAt = createdAt;
    }
}
