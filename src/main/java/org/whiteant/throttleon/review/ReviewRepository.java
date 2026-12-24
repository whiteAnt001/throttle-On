package org.whiteant.throttleon.review;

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

    List<Review> findTop5ByRevieweeIdAndCommentNotOrderByIdDesc(Long revieweeId, String comment);
}
