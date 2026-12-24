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
    List<Ride> findByDepartureAtGreaterThanAndDepartureAtLessThanOrderByDepartureAt(LocalDateTime from, LocalDateTime to);

    @Query("select r from Ride r where :memberId member of r.memberIds and r.departureAt <= :now order by r.departureAt desc")
    List<Ride> findPast(Long memberId, LocalDateTime now, Limit limit);

    /** 동시에 참여해도 정원을 넘지 않도록 벙을 잠근다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Ride> findWithLockById(Long id);
}
