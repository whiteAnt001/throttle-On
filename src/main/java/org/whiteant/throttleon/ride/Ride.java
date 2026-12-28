package org.whiteant.throttleon.ride;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.whiteant.throttleon.member.Member;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Ride {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(30)")
    private RideKind kind;

    /** 집결지 기준 지역 */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(30)")
    private Region region;

    @Column(nullable = false)
    private LocalDateTime departureAt;

    @Column(nullable = false, length = 30)
    private String destination;

    @Column(nullable = false, length = 30)
    private String meetingPoint;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(30)")
    private CcLimit cc;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(30)")
    private Pace pace;

    @Column(nullable = false)
    private int capacity;

    @Column(nullable = false, length = 100)
    private String comment;

    /** 취소하지 않은 벙은 null */
    private LocalDateTime canceledAt;

    /** 출발 전 알림을 보냈거나 보낼 필요가 없으면 그 시각, 아직이면 null */
    private LocalDateTime remindedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Member host;

    /** 참여한 회원 ID. 벙을 만든 사람도 포함한다. */
    @ElementCollection
    @CollectionTable(name = "ride_participant", joinColumns = @JoinColumn(name = "ride_id"))
    @Column(name = "member_id", nullable = false)
    private Set<Long> memberIds = new HashSet<>();

    @Builder
    private Ride(RideKind kind, Region region, LocalDateTime departureAt, String destination, String meetingPoint,
                 CcLimit cc, Pace pace, int capacity, String comment, Member host) {
        this.kind = kind;
        this.region = region;
        this.departureAt = departureAt;
        this.destination = destination;
        this.meetingPoint = meetingPoint;
        this.cc = cc;
        this.pace = pace;
        this.capacity = capacity;
        this.comment = comment;
        this.host = host;
        this.memberIds.add(host.getId());
    }

    public boolean isJoinedBy(Long memberId) {
        return memberIds.contains(memberId);
    }

    public boolean isFull() {
        return memberIds.size() >= capacity;
    }

    public boolean isDeparted(LocalDateTime now) {
        return !departureAt.isAfter(now);
    }

    public boolean isChatOpen(LocalDateTime now) {
        return now.isBefore(departureAt.plusDays(1));
    }

    public void join(Long memberId) {
        memberIds.add(memberId);
    }

    public void leave(Long memberId) {
        memberIds.remove(memberId);
    }

    public boolean isHostedBy(Long memberId) {
        return host.getId().equals(memberId);
    }

    public boolean isCanceled() {
        return canceledAt != null;
    }

    public void cancel(LocalDateTime now) {
        canceledAt = now;
    }

    public boolean needsReminder(LocalDateTime now) {
        return remindedAt == null && !isCanceled() && !isDeparted(now);
    }

    public void remind(LocalDateTime now) {
        remindedAt = now;
    }
}
