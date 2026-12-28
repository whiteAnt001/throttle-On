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
import org.whiteant.throttleon.notification.NotificationKind;
import org.whiteant.throttleon.notification.NotificationService;
import org.whiteant.throttleon.report.BannedWords;
import org.whiteant.throttleon.report.Report;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RideService {

    private static final Long ANONYMOUS = -1L;
    private static final Duration REMIND_BEFORE = Duration.ofHours(1);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final RideRepository rideRepository;
    private final MemberService memberService;
    private final BlockService blockService;
    private final NotificationService notificationService;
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
        // 곧 출발하는 벙을 방금 만든 사람에게 또 알리지 않는다.
        if (!departureAt.isAfter(now.plus(REMIND_BEFORE))) {
            ride.remind(now);
        }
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
            notifyHost(NotificationKind.JOINED, ride, "한 분이 참여했어요.");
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
            notifyHost(NotificationKind.LEFT, ride, "한 분이 참여를 취소했어요.");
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
        cancel(ride, now, memberId);
        return RideResponse.of(ride, memberId, now, relation.hasBlockedMember(ride));
    }

    @Transactional
    public void cancelByAdmin(Long id) {
        LocalDateTime now = LocalDateTime.now(clock);
        Ride ride = rideRepository.findWithLockById(id).orElseThrow(this::notFound);
        checkChangeable(ride, now);
        cancel(ride, now, null);
    }

    /** 정지된 회원이 연 벙은 취소하고, 참여한 벙에서는 뺀다. 이미 출발한 벙은 그대로 둔다. */
    @Transactional
    public void removeFromUpcoming(Long memberId) {
        LocalDateTime now = LocalDateTime.now(clock);
        for (Long id : rideRepository.findOpenIdsJoinedBy(memberId, now)) {
            Ride ride = rideRepository.findWithLockById(id).orElseThrow(this::notFound);
            if (ride.isHostedBy(memberId)) {
                cancel(ride, now, memberId);
            } else {
                ride.leave(memberId);
                notifyHost(NotificationKind.LEFT, ride, "한 분이 참여를 취소했어요.");
            }
        }
    }

    /** 출발이 한 시간 안으로 다가온 벙의 참여자에게 한 번만 알린다. */
    @Transactional
    public void remindDeparture() {
        LocalDateTime now = LocalDateTime.now(clock);
        for (Long id : rideRepository.findIdsToRemind(now, now.plus(REMIND_BEFORE))) {
            // 그사이 취소됐을 수 있어 잠근 뒤 다시 확인한다.
            rideRepository.findWithLockById(id).filter(ride -> ride.needsReminder(now)).ifPresent(ride -> {
                ride.remind(now);
                notificationService.send(NotificationKind.DEPARTURE_SOON, ride, ride.getMemberIds(),
                        "곧 %s에 출발해요. 집결지를 확인해 주세요.".formatted(ride.getDepartureAt().format(TIME)));
            });
        }
    }

    /** @param canceledBy 직접 취소해서 알릴 필요가 없는 회원. 운영자가 취소했으면 null */
    private void cancel(Ride ride, LocalDateTime now, Long canceledBy) {
        ride.cancel(now);
        notificationService.send(NotificationKind.RIDE_CANCELED, ride,
                ride.getMemberIds().stream().filter(id -> !id.equals(canceledBy)).toList(), "벙이 취소됐어요.");
    }

    private void notifyHost(NotificationKind kind, Ride ride, String text) {
        notificationService.send(kind, ride, List.of(ride.getHost().getId()),
                "%s 지금 %d/%d명이에요.".formatted(text, ride.getMemberIds().size(), ride.getCapacity()));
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
