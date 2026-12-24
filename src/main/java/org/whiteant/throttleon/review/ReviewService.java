package org.whiteant.throttleon.review;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Limit;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.whiteant.throttleon.member.MemberRepository;
import org.whiteant.throttleon.report.BannedWords;
import org.whiteant.throttleon.report.Report;
import org.whiteant.throttleon.ride.Ride;
import org.whiteant.throttleon.ride.RideRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService {

    private static final int PAST_RIDE_LIMIT = 20;
    private static final int COMMENT_LIMIT = 5;
    private static final Long ANONYMOUS = -1L;

    private final ReviewRepository reviewRepository;
    private final RideRepository rideRepository;
    private final MemberRepository memberRepository;
    private final Clock clock;

    /** 내가 다녀온 벙. 최근 것부터 보여준다. */
    public List<PastRideResponse> findPastRides(Long memberId) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Ride> rides = rideRepository.findPast(memberId, now, Limit.of(PAST_RIDE_LIMIT));
        Map<Long, Long> reviewed = reviewRepository
                .findByReviewerIdAndRideIdIn(memberId, rides.stream().map(Ride::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(Review::getRideId, Collectors.counting()));
        return rides.stream()
                .map(ride -> PastRideResponse.of(ride, reviewed.getOrDefault(ride.getId(), 0L), now))
                .toList();
    }

    /** 나를 뺀 같은 벙 참여자 */
    public List<ReviewTargetResponse> findTargets(Long rideId, Long memberId) {
        Ride ride = getReviewableRide(rideId, memberId);
        Map<Long, Review> reviews = reviewRepository.findByReviewerIdAndRideIdIn(memberId, List.of(rideId)).stream()
                .collect(Collectors.toMap(Review::getRevieweeId, Function.identity()));
        return memberRepository.findAllById(ride.getMemberIds()).stream()
                .filter(member -> !member.getId().equals(memberId) && !member.isWithdrawn())
                .map(member -> {
                    Review review = reviews.get(member.getId());
                    return new ReviewTargetResponse(member.getId(), member.getNickname(), member.getBike(),
                            review != null,
                            review == null ? null : review.getId(),
                            review == null ? "" : review.getComment());
                })
                .toList();
    }

    @Transactional
    public void create(Long rideId, ReviewRequest request, Long memberId) {
        BannedWords.check(request.comment());
        Ride ride = getReviewableRide(rideId, memberId);
        if (request.revieweeId().equals(memberId) || !ride.isJoinedBy(request.revieweeId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "같이 탄 사람만 평가할 수 있어요.");
        }
        if (reviewRepository.existsByRideIdAndReviewerIdAndRevieweeId(rideId, memberId, request.revieweeId())) {
            throw alreadyReviewed();
        }
        try {
            reviewRepository.saveAndFlush(Review.builder()
                    .rideId(rideId)
                    .reviewerId(memberId)
                    .revieweeId(request.revieweeId())
                    .punctuality(request.punctuality())
                    .safety(request.safety())
                    .manner(request.manner())
                    .comment(request.comment().strip())
                    .build());
        } catch (DataIntegrityViolationException e) {
            throw alreadyReviewed();
        }
    }

    /** 쓴 사람만 지울 수 있다. 받은 사람은 신고할 수 있다. */
    @Transactional
    public void deleteComment(Long reviewId, Long memberId) {
        reviewRepository.findById(reviewId)
                .filter(review -> review.getReviewerId().equals(memberId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "지울 한줄평이 없어요."))
                .deleteComment();
    }

    /** 벙을 연 사람이 지금까지 받은 평가 */
    public ReviewSummaryResponse findHostSummary(Long rideId, Long viewerId) {
        return findSummary(getRide(rideId).getHost().getId(), viewerId);
    }

    /** 회원이 지금까지 받은 평가 */
    public ReviewSummaryResponse findSummary(Long memberId, Long viewerId) {
        ReviewAverage average = reviewRepository.findAverage(memberId);
        List<ReviewCommentResponse> comments = reviewRepository.findVisibleComments(
                        memberId, viewerId == null ? ANONYMOUS : viewerId, Report.HIDE_COUNT, Limit.of(COMMENT_LIMIT))
                .stream()
                .map(review -> new ReviewCommentResponse(review.getId(), review.getComment(),
                        review.getReviewerId().equals(viewerId)))
                .toList();
        return new ReviewSummaryResponse(average.count(), average.punctuality(), average.safety(), average.manner(),
                comments);
    }

    private Ride getReviewableRide(Long rideId, Long memberId) {
        Ride ride = getRide(rideId);
        if (!ride.isJoinedBy(memberId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "참여한 벙만 평가할 수 있어요.");
        }
        if (ride.isCanceled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "취소된 벙은 평가할 수 없어요.");
        }
        if (!ride.isDeparted(LocalDateTime.now(clock))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "출발 시간이 지나면 평가할 수 있어요.");
        }
        return ride;
    }

    private Ride getRide(Long rideId) {
        return rideRepository.findById(rideId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "찾으시는 벙이 없어요."));
    }

    private ResponseStatusException alreadyReviewed() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "이미 평가를 남겼어요.");
    }
}
