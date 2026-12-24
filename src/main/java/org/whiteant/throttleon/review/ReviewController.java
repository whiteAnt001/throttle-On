package org.whiteant.throttleon.review;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @GetMapping("/me/past-rides")
    public List<PastRideResponse> findPastRides(@AuthenticationPrincipal Long memberId) {
        return reviewService.findPastRides(memberId);
    }

    @GetMapping("/rides/{rideId}/review-targets")
    public List<ReviewTargetResponse> findTargets(@PathVariable Long rideId, @AuthenticationPrincipal Long memberId) {
        return reviewService.findTargets(rideId, memberId);
    }

    @PostMapping("/rides/{rideId}/reviews")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void create(@PathVariable Long rideId, @Valid @RequestBody ReviewRequest request,
                       @AuthenticationPrincipal Long memberId) {
        reviewService.create(rideId, request, memberId);
    }

    @GetMapping("/rides/{rideId}/host-reviews")
    public ReviewSummaryResponse findHostSummary(@PathVariable Long rideId,
                                                 @AuthenticationPrincipal Long viewerId) {
        return reviewService.findHostSummary(rideId, viewerId);
    }

    @GetMapping("/members/{memberId}/reviews")
    public ReviewSummaryResponse findSummary(@PathVariable Long memberId, @AuthenticationPrincipal Long viewerId) {
        return reviewService.findSummary(memberId, viewerId);
    }

    @DeleteMapping("/reviews/{reviewId}/comment")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(@PathVariable Long reviewId, @AuthenticationPrincipal Long memberId) {
        reviewService.deleteComment(reviewId, memberId);
    }
}
