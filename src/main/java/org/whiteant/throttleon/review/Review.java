package org.whiteant.throttleon.review;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

/** 같은 벙을 탄 사람에게 남긴 평가. 한 벙에서 한 사람에게 한 번만 남길 수 있다. */
@Entity
@Getter
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"ride_id", "reviewer_id", "reviewee_id"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long rideId;

    @Column(nullable = false)
    private Long reviewerId;

    @Column(nullable = false)
    private Long revieweeId;

    /** 약속 시간 1~5 */
    @Column(nullable = false)
    private int punctuality;

    /** 안전 운전 1~5 */
    @Column(nullable = false)
    private int safety;

    /** 매너 1~5 */
    @Column(nullable = false)
    private int manner;

    @Column(nullable = false, length = 50)
    private String comment;

    /** 운영자가 숨긴 한줄평. 숨기지 않았으면 null */
    private LocalDateTime commentHiddenAt;

    @Builder
    private Review(Long rideId, Long reviewerId, Long revieweeId,
                   int punctuality, int safety, int manner, String comment) {
        this.rideId = rideId;
        this.reviewerId = reviewerId;
        this.revieweeId = revieweeId;
        this.punctuality = punctuality;
        this.safety = safety;
        this.manner = manner;
        this.comment = comment;
    }

    /** 별점은 남기고 한줄평만 지운다. */
    public void deleteComment() {
        this.comment = "";
    }

    public void hide(LocalDateTime now) {
        commentHiddenAt = now;
    }
}
