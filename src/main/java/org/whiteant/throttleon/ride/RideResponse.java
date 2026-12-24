package org.whiteant.throttleon.ride;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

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
        String comment,
        Long hostId,
        String hostName,
        String hostBike
) {

    public static RideResponse of(Ride ride, Long memberId, LocalDateTime now) {
        return new RideResponse(
                ride.getId(),
                ride.getKind(),
                ride.getRegion(),
                ride.getDepartureAt().toLocalDate(),
                ride.getDepartureAt().toLocalTime(),
                ride.getDestination(),
                ride.getMeetingPoint(),
                ride.getCc(),
                ride.getPace(),
                ride.getMemberIds().size(),
                ride.getCapacity(),
                ride.isJoinedBy(memberId),
                ride.isDeparted(now),
                ride.isCanceled(),
                ride.getComment(),
                ride.getHost().getId(),
                ride.getHost().getNickname(),
                ride.getHost().getBike());
    }
}
