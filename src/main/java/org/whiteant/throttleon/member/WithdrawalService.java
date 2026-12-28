package org.whiteant.throttleon.member;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.whiteant.throttleon.auth.AuthService;
import org.whiteant.throttleon.block.BlockRepository;
import org.whiteant.throttleon.notification.NotificationRepository;
import org.whiteant.throttleon.report.ReportRepository;
import org.whiteant.throttleon.report.ReportTarget;
import org.whiteant.throttleon.ride.RideService;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class WithdrawalService {

    private final MemberRepository memberRepository;
    private final BlockRepository blockRepository;
    private final ReportRepository reportRepository;
    private final NotificationRepository notificationRepository;
    private final RideService rideService;
    private final AuthService authService;
    private final Clock clock;

    /** 개인정보는 지우고, 다녀온 벙과 주고받은 평가는 남긴다. */
    @Transactional
    public void withdraw(Long memberId) {
        LocalDateTime now = LocalDateTime.now(clock);
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        member.withdraw(now);
        rideService.removeFromUpcoming(memberId);
        reportRepository.findByTargetTypeAndTargetIdAndResolvedAtIsNull(ReportTarget.MEMBER, memberId)
                .forEach(report -> report.resolve(now));
        blockRepository.deleteAllOf(memberId);
        notificationRepository.deleteByMemberId(memberId);
        authService.logoutAll(memberId);
    }
}
