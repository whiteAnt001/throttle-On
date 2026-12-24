package org.whiteant.throttleon.ride;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.whiteant.throttleon.block.BlockRelation;
import org.whiteant.throttleon.block.BlockService;
import org.whiteant.throttleon.member.Member;
import org.whiteant.throttleon.member.MemberResponse;
import org.whiteant.throttleon.member.MemberService;
import org.whiteant.throttleon.report.BannedWords;
import org.whiteant.throttleon.report.Report;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RideService {

    private static final Long ANONYMOUS = -1L;

    private final RideRepository rideRepository;
    private final MemberService memberService;
    private final BlockService blockService;
    private final Clock clock;

    /** 오늘 아직 출발하지 않은 벙. 신고가 쌓였거나 내가 신고한 벙은 뺀다. */
    public List<RideResponse> findToday(Long memberId) {
        LocalDateTime now = LocalDateTime.now(clock);
        BlockRelation relation = blockService.findRelation(memberId);
        LocalDateTime tomorrow = now.toLocalDate().plusDays(1).atStartOfDay();
        return rideRepository.findOpen(now, tomorrow, memberId == null ? ANONYMOUS : memberId, Report.HIDE_COUNT)
                .stream()
                .filter(ride -> !relation.hides(ride))
                .map(ride -> RideResponse.of(ride, memberId, now, relation.hasBlockedMember(ride)))
                .toList();
    }

    /** 내가 참여한 출발 전 벙 */
    public List<RideResponse> findUpcoming(Long memberId) {
        LocalDateTime now = LocalDateTime.now(clock);
        BlockRelation relation = blockService.findRelation(memberId);
        return rideRepository.findUpcoming(memberId, now).stream()
                .map(ride -> RideResponse.of(ride, memberId, now, relation.hasBlockedMember(ride)))
                .toList();
    }

    public RideResponse find(Long id, Long memberId) {
        LocalDateTime now = LocalDateTime.now(clock);
        BlockRelation relation = blockService.findRelation(memberId);
        return rideRepository.findById(id)
                .filter(ride -> !relation.hides(ride))
                .map(ride -> RideResponse.of(ride, memberId, now, relation.hasBlockedMember(ride)))
                .orElseThrow(this::notFound);
    }

    /** 벙을 연 사람을 뺀 참여자 */
    public List<MemberResponse> findGuests(Long id, Long memberId) {
        BlockRelation relation = blockService.findRelation(memberId);
        Ride ride = rideRepository.findById(id)
                .filter(found -> !relation.hides(found))
                .orElseThrow(this::notFound);
        return memberService.findAll(ride.getMemberIds()).stream()
                .filter(member -> !member.id().equals(ride.getHost().getId()))
                .toList();
    }

    @Transactional
    public RideResponse create(RideCreateRequest request, Long memberId) {
        BannedWords.check(request.destination(), request.meetingPoint(), request.comment());
        BlockRelation relation = blockService.findRelation(memberId);
        Member host = memberService.getWithProfile(memberId);
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime departureAt = now.toLocalDate().atTime(request.departureTime());
        if (!departureAt.isAfter(now)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "이미 지난 시간이에요. 출발 시간을 바꿔주세요.");
        }

        Ride ride = rideRepository.save(Ride.builder()
                .kind(request.kind())
                .region(request.region())
                .departureAt(departureAt)
                .destination(request.destination().strip())
                .meetingPoint(request.meetingPoint().strip())
                .cc(request.cc())
                .pace(request.pace())
                .capacity(request.capacity())
                .comment(request.comment().strip())
                .host(host)
                .build());
        return RideResponse.of(ride, memberId, now, relation.hasBlockedMember(ride));
    }

    @Transactional
    public RideResponse join(Long id, Long memberId) {
        memberService.getWithProfile(memberId);
        BlockRelation relation = blockService.findRelation(memberId);
        LocalDateTime now = LocalDateTime.now(clock);
        Ride ride = rideRepository.findWithLockById(id).orElseThrow(this::notFound);
        // 차단당한 사실이 드러나지 않도록 없는 벙과 똑같이 답한다.
        if (relation.hides(ride)) {
            throw notFound();
        }
        if (!ride.isJoinedBy(memberId)) {
            checkChangeable(ride, now);
            if (ride.isFull()) {
                throw conflict("자리가 모두 찼어요.");
            }
            ride.join(memberId);
        }
        return RideResponse.of(ride, memberId, now, relation.hasBlockedMember(ride));
    }

    @Transactional
    public RideResponse leave(Long id, Long memberId) {
        BlockRelation relation = blockService.findRelation(memberId);
        LocalDateTime now = LocalDateTime.now(clock);
        Ride ride = rideRepository.findWithLockById(id).orElseThrow(this::notFound);
        if (ride.isHostedBy(memberId)) {
            throw conflict("여는 사람은 빠질 수 없어요. 벙을 취소해 주세요.");
        }
        if (ride.isJoinedBy(memberId)) {
            checkChangeable(ride, now);
            ride.leave(memberId);
        }
        return RideResponse.of(ride, memberId, now, relation.hasBlockedMember(ride));
    }

    @Transactional
    public RideResponse cancel(Long id, Long memberId) {
        BlockRelation relation = blockService.findRelation(memberId);
        LocalDateTime now = LocalDateTime.now(clock);
        Ride ride = rideRepository.findWithLockById(id).orElseThrow(this::notFound);
        if (!ride.isHostedBy(memberId)) {
            throw conflict("여는 사람만 취소할 수 있어요.");
        }
        checkChangeable(ride, now);
        ride.cancel(now);
        return RideResponse.of(ride, memberId, now, relation.hasBlockedMember(ride));
    }

    @Transactional
    public void cancelByAdmin(Long id) {
        LocalDateTime now = LocalDateTime.now(clock);
        Ride ride = rideRepository.findWithLockById(id).orElseThrow(this::notFound);
        checkChangeable(ride, now);
        ride.cancel(now);
    }

    /** 정지된 회원이 연 벙은 취소하고, 참여한 벙에서는 뺀다. 이미 출발한 벙은 그대로 둔다. */
    @Transactional
    public void removeFromUpcoming(Long memberId) {
        LocalDateTime now = LocalDateTime.now(clock);
        for (Long id : rideRepository.findOpenIdsJoinedBy(memberId, now)) {
            Ride ride = rideRepository.findWithLockById(id).orElseThrow(this::notFound);
            if (ride.isHostedBy(memberId)) {
                ride.cancel(now);
            } else {
                ride.leave(memberId);
            }
        }
    }

    private void checkChangeable(Ride ride, LocalDateTime now) {
        if (ride.isCanceled()) {
            throw conflict("취소된 벙이에요.");
        }
        if (ride.isDeparted(now)) {
            throw conflict("이미 출발한 벙이에요.");
        }
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "찾으시는 벙이 없어요.");
    }
}
