package org.whiteant.throttleon.admin;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.whiteant.throttleon.auth.AuthService;
import org.whiteant.throttleon.chat.ChatMessage;
import org.whiteant.throttleon.chat.ChatMessageRepository;
import org.whiteant.throttleon.config.AppProperties;
import org.whiteant.throttleon.member.Member;
import org.whiteant.throttleon.member.MemberRepository;
import org.whiteant.throttleon.member.MemberResponse;
import org.whiteant.throttleon.report.Report;
import org.whiteant.throttleon.report.ReportRepository;
import org.whiteant.throttleon.report.ReportTarget;
import org.whiteant.throttleon.review.Review;
import org.whiteant.throttleon.review.ReviewRepository;
import org.whiteant.throttleon.ride.Ride;
import org.whiteant.throttleon.ride.RideRepository;
import org.whiteant.throttleon.ride.RideService;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminService {

    private final ReportRepository reportRepository;
    private final ReviewRepository reviewRepository;
    private final RideRepository rideRepository;
    private final MemberRepository memberRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final RideService rideService;
    private final AuthService authService;
    private final AppProperties appProperties;
    private final Clock clock;

    /** 아직 처리하지 않은 신고. 많이 신고된 것부터 보여준다. */
    public List<ReportedResponse> findReported() {
        Collection<List<Report>> groups = reportRepository.findByResolvedAtIsNullOrderById().stream()
                .collect(Collectors.groupingBy(report -> List.of(report.getTargetType(), report.getTargetId()),
                        LinkedHashMap::new, Collectors.toList()))
                .values();
        return groups.stream()
                .sorted(Comparator.comparingInt((List<Report> reports) -> reports.size()).reversed())
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public void resolve(ResolveRequest request) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Report> reports = reportRepository.findByTargetTypeAndTargetIdAndResolvedAtIsNull(
                request.targetType(), request.targetId());
        if (reports.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "이미 처리한 신고예요.");
        }

        reports.forEach(report -> report.resolve(now));
        switch (request.action()) {
            case DISMISS -> { }
            case TAKE_DOWN -> takeDown(request.targetType(), request.targetId(), now);
            case SUSPEND -> {
                if (request.targetType() == ReportTarget.REVIEW || request.targetType() == ReportTarget.MESSAGE) {
                    takeDown(request.targetType(), request.targetId(), now);
                }
                suspend(findOwner(request.targetType(), request.targetId()), now);
            }
        }
    }

    public List<MemberResponse> findSuspended() {
        return memberRepository.findBySuspendedAtIsNotNullOrderBySuspendedAtDesc().stream()
                .map(MemberResponse::of)
                .toList();
    }

    @Transactional
    public void unsuspend(Long memberId) {
        getMember(memberId).unsuspend();
    }

    private ReportedResponse toResponse(List<Report> reports) {
        ReportTarget targetType = reports.getFirst().getTargetType();
        Long targetId = reports.getFirst().getTargetId();
        Member owner = findOwner(targetType, targetId);
        return switch (targetType) {
            case REVIEW -> ReportedResponse.of(targetType, targetId, getReview(targetId).getComment(), owner,
                    true, reports);
            case MEMBER -> ReportedResponse.of(targetType, targetId,
                    joinLines(owner.getNickname(), owner.getBike(), owner.getIntro()), owner, false, reports);
            case RIDE -> {
                Ride ride = getRide(targetId);
                boolean canCancel = !ride.isCanceled() && !ride.isDeparted(LocalDateTime.now(clock));
                yield ReportedResponse.of(targetType, targetId,
                        joinLines(ride.getDestination(), ride.getMeetingPoint(), ride.getComment()), owner,
                        canCancel, reports);
            }
            case MESSAGE -> ReportedResponse.of(targetType, targetId, getMessage(targetId).getText(), owner,
                    true, reports);
        };
    }

    private void takeDown(ReportTarget targetType, Long targetId, LocalDateTime now) {
        switch (targetType) {
            case REVIEW -> getReview(targetId).hide(now);
            case MESSAGE -> getMessage(targetId).hide(now);
            case RIDE -> rideService.cancelByAdmin(targetId);
            case MEMBER -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "회원은 숨길 수 없어요.");
        }
    }

    /** 바로 로그아웃되고, 출발 전인 벙에서도 빠진다. */
    private void suspend(Member member, LocalDateTime now) {
        if (appProperties.isAdmin(member.getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "운영자는 정지할 수 없어요.");
        }
        if (member.isWithdrawn()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "이미 탈퇴한 회원이에요.");
        }
        member.suspend(now);
        authService.logoutAll(member.getId());
        rideService.removeFromUpcoming(member.getId());
    }

    private Member findOwner(ReportTarget targetType, Long targetId) {
        return switch (targetType) {
            case REVIEW -> getMember(getReview(targetId).getReviewerId());
            case MEMBER -> getMember(targetId);
            case RIDE -> getRide(targetId).getHost();
            case MESSAGE -> getMember(getMessage(targetId).getSenderId());
        };
    }

    private Review getReview(Long id) {
        return reviewRepository.findById(id).orElseThrow(this::notFound);
    }

    private ChatMessage getMessage(Long id) {
        return chatMessageRepository.findById(id).orElseThrow(this::notFound);
    }

    private Ride getRide(Long id) {
        return rideRepository.findById(id).orElseThrow(this::notFound);
    }

    private Member getMember(Long id) {
        return memberRepository.findById(id).orElseThrow(this::notFound);
    }

    private String joinLines(String... lines) {
        return Arrays.stream(lines)
                .filter(line -> line != null && !line.isBlank())
                .collect(Collectors.joining("\n"));
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "찾으시는 대상이 없어요.");
    }
}
