package org.whiteant.throttleon.review;

import org.whiteant.throttleon.ride.Ride;
import org.whiteant.throttleon.ride.RideKind;

import java.time.LocalDate;

/** @param canReview 아직 평가하지 않은 사람이 남아 있는지 */
public record PastRideResponse(Long id, RideKind kind, String destination, LocalDate departureDate,
                               boolean canReview) {

    public static PastRideResponse of(Ride ride, long reviewed) {
        return new PastRideResponse(ride.getId(), ride.getKind(), ride.getDestination(),
                ride.getDepartureAt().toLocalDate(), reviewed < ride.getMemberIds().size() - 1);
    }
}
