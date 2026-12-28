package org.whiteant.throttleon.ride;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RideRepository extends JpaRepository<Ride, Long> {

    @EntityGraph(attributePaths = {"memberIds", "host"})
    @Query("""
            select r from Ride r
            where r.departureAt > :from and r.departureAt < :to and r.canceledAt is null
              and (select count(p) from Report p where p.targetType = org.whiteant.throttleon.report.ReportTarget.RIDE
                    and p.targetId = r.id and p.resolvedAt is null) < :hideCount
              and not exists (select 1 from Report p where p.targetType = org.whiteant.throttleon.report.ReportTarget.RIDE
                    and p.targetId = r.id and p.reporterId = :viewerId)
            order by r.departureAt
            """)
    List<Ride> findOpen(LocalDateTime from, LocalDateTime to, Long viewerId, long hideCount);

    /** 취소된 벙도 참여자가 알 수 있도록 포함한다. */
    @Query("select r from Ride r where :memberId member of r.memberIds and r.departureAt > :now order by r.departureAt")
    List<Ride> findUpcoming(Long memberId, LocalDateTime now);

    @Query("select r.id from Ride r where :memberId member of r.memberIds and r.departureAt > :now and r.canceledAt is null order by r.id")
    List<Long> findOpenIdsJoinedBy(Long memberId, LocalDateTime now);

    @Query("select r.id from Ride r where r.departureAt > :now and r.departureAt <= :until and r.canceledAt is null and r.remindedAt is null order by r.id")
    List<Long> findIdsToRemind(LocalDateTime now, LocalDateTime until);

    @Query("select r from Ride r where :memberId member of r.memberIds and r.departureAt <= :now and r.canceledAt is null order by r.departureAt desc")
    List<Ride> findPast(Long memberId, LocalDateTime now, Limit limit);

    /** 동시에 참여해도 정원을 넘지 않도록 벙을 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Ride> findWithLockById(Long id);
}
