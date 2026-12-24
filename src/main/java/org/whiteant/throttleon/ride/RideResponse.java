package org.whiteant.throttleon.ride;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** @param meetingPoint 로그인하지 않은 사람에게는 null. 모이는 곳이 아무에게나 보이지 않게 한다. */
public record RideResponse(
        Long id,
        RideKind kind,
        Region region,
        LocalDate departureDate,
        @JsonFormat(pattern = "HH:mm") LocalTime departureTime,
        String destination,
        String meetingPoint,
        CcLimit cc,
        Pace pace,
        int joined,
        int capacity,
        boolean isJoined,
        boolean isDeparted,
        boolean isCanceled,
        boolean hasBlockedMember,
        boolean isChatOpen,
        String comment,
        Long hostId,
        String hostName,
        String hostBike
) {

    public static RideResponse of(Ride ride, Long memberId, LocalDateTime now, boolean hasBlockedMember) {
        return new RideResponse(
                ride.getId(),
                ride.getKind(),
                ride.getRegion(),
                ride.getDepartureAt().toLocalDate(),
                ride.getDepartureAt().toLocalTime(),
                ride.getDestination(),
                memberId == null ? null : ride.getMeetingPoint(),
                ride.getCc(),
                ride.getPace(),
                ride.getMemberIds().size(),
                ride.getCapacity(),
                ride.isJoinedBy(memberId),
                ride.isDeparted(now),
                ride.isCanceled(),
                hasBlockedMember,
                ride.isJoinedBy(memberId) && ride.isChatOpen(now),
                ride.getComment(),
                ride.getHost().getId(),
                ride.getHost().getNickname(),
                ride.getHost().getBike());
    }
}
