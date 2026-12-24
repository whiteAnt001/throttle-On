package org.whiteant.throttleon.review;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findByReviewerIdAndRideIdIn(Long reviewerId, Collection<Long> rideIds);

    boolean existsByRideIdAndReviewerIdAndRevieweeId(Long rideId, Long reviewerId, Long revieweeId);

    @Query("""
            select new org.whiteant.throttleon.review.ReviewAverage(
                count(r), avg(r.punctuality), avg(r.safety), avg(r.manner))
            from Review r where r.revieweeId = :revieweeId
            """)
    ReviewAverage findAverage(Long revieweeId);

    /** 신고가 쌓였거나 보는 사람이 신고한 한줄평은 뺀다. */
    @Query("""
            select r from Review r
            where r.revieweeId = :revieweeId and r.comment <> '' and r.commentHiddenAt is null
              and (select count(p) from Report p where p.targetType = org.whiteant.throttleon.report.ReportTarget.REVIEW
                    and p.targetId = r.id and p.resolvedAt is null) < :hideCount
              and not exists (select 1 from Report p where p.targetType = org.whiteant.throttleon.report.ReportTarget.REVIEW
                    and p.targetId = r.id and p.reporterId = :viewerId)
            order by r.id desc
            """)
    List<Review> findVisibleComments(Long revieweeId, Long viewerId, long hideCount, Limit limit);
}
