package org.whiteant.throttleon.report;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** 한 사람이 같은 대상을 한 번만 신고할 수 있다. */
@Entity
@Getter
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"reporter_id", "target_type", "target_id"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Report {

    /** 서로 다른 사람이 이만큼 신고하면 운영자가 확인하기 전까지 숨긴다. */
    public static final long HIDE_COUNT = 3;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long reporterId;

    // enum 칸으로 만들면 나중에 값을 늘려도 이미 있는 DB에는 반영되지 않아 문자열로 저장한다.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(30)")
    private ReportTarget targetType;

    @Column(nullable = false)
    private Long targetId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(30)")
    private ReportReason reason;

    @Column(nullable = false, length = 200)
    private String detail;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    /** 운영자가 아직 처리하지 않았으면 null */
    private LocalDateTime resolvedAt;

    @Builder
    private Report(Long reporterId, ReportTarget targetType, Long targetId, ReportReason reason, String detail,
                   LocalDateTime createdAt) {
        this.reporterId = reporterId;
        this.targetType = targetType;
        this.targetId = targetId;
        this.reason = reason;
        this.detail = detail;
        this.createdAt = createdAt;
    }

    public void resolve(LocalDateTime now) {
        resolvedAt = now;
    }
}
