package org.whiteant.throttleon.notification;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.whiteant.throttleon.ride.Ride;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class NotificationService {

    private static final int LIST_LIMIT = 50;

    private final NotificationRepository notificationRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<NotificationResponse> find(Long memberId) {
        return notificationRepository.findByMemberIdOrderByIdDesc(memberId, Limit.of(LIST_LIMIT)).stream()
                .map(NotificationResponse::of)
                .toList();
    }

    /** 목록을 보는 사이에 온 알림까지 읽은 것이 되지 않도록, 화면에 보인 마지막 알림까지만 읽음으로 바꾼다. */
    public void read(Long memberId, Long lastId) {
        notificationRepository.read(memberId, lastId, LocalDateTime.now(clock));
    }

    public void readChat(Long memberId, Long rideId) {
        notificationRepository.readChat(memberId, rideId, LocalDateTime.now(clock));
    }

    public void send(NotificationKind kind, Ride ride, Collection<Long> memberIds, String text) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<Long> receivers = List.copyOf(memberIds);
        if (receivers.isEmpty()) {
            return;
        }
        notificationRepository.saveAll(receivers.stream()
                .map(memberId -> new Notification(memberId, kind, ride.getId(), ride.getDestination(), text, now))
                .toList());
        eventPublisher.publishEvent(new PushEvent(receivers, ride.getDestination(), text,
                NotificationResponse.path(kind, ride.getId())));
    }

    /** 메시지마다 울리지 않도록, 앞선 새 메시지 알림을 아직 읽지 않은 사람에게는 다시 보내지 않는다. */
    public void sendChat(Ride ride, Collection<Long> memberIds) {
        Set<Long> unread = notificationRepository.findMemberIdsWithUnreadChat(ride.getId());
        send(NotificationKind.CHAT, ride, memberIds.stream().filter(id -> !unread.contains(id)).toList(),
                "새 메시지가 있어요.");
    }
}
