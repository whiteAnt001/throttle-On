package org.whiteant.throttleon.report;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.whiteant.throttleon.chat.ChatMessage;
import org.whiteant.throttleon.chat.ChatMessageRepository;
import org.whiteant.throttleon.member.Member;
import org.whiteant.throttleon.member.MemberRepository;
import org.whiteant.throttleon.review.Review;
import org.whiteant.throttleon.review.ReviewRepository;
import org.whiteant.throttleon.ride.RideRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final ReportRepository reportRepository;
    private final ReviewRepository reviewRepository;
    private final MemberRepository memberRepository;
    private final RideRepository rideRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final Clock clock;

    @Transactional
    public void create(ReportRequest request, Long memberId) {
        Long ownerId = findOwnerId(request.targetType(), request.targetId(), memberId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "신고할 대상이 없어요."));
        if (ownerId.equals(memberId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "내 것은 신고할 수 없어요.");
        }
        if (reportRepository.existsByReporterIdAndTargetTypeAndTargetId(
                memberId, request.targetType(), request.targetId())) {
            throw alreadyReported();
        }
        try {
            reportRepository.saveAndFlush(Report.builder()
                    .reporterId(memberId)
                    .targetType(request.targetType())
                    .targetId(request.targetId())
                    .reason(request.reason())
                    .detail(request.detail().strip())
                    .createdAt(LocalDateTime.now(clock))
                    .build());
        } catch (DataIntegrityViolationException e) {
            throw alreadyReported();
        }
    }

    private Optional<Long> findOwnerId(ReportTarget targetType, Long targetId, Long memberId) {
        return switch (targetType) {
            case REVIEW -> reviewRepository.findById(targetId).map(Review::getReviewerId);
            case MEMBER -> memberRepository.findById(targetId).map(Member::getId);
            case RIDE -> rideRepository.findById(targetId).map(ride -> ride.getHost().getId());
            // 같은 벙에 있는 사람만 메시지를 볼 수 있다.
            case MESSAGE -> chatMessageRepository.findById(targetId)
                    .filter(message -> rideRepository.findById(message.getRideId())
                            .filter(ride -> ride.isJoinedBy(memberId)).isPresent())
                    .map(ChatMessage::getSenderId);
        };
    }

    private ResponseStatusException alreadyReported() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "이미 신고했어요.");
    }
}
