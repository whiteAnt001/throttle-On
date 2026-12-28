package org.whiteant.throttleon.chat;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.whiteant.throttleon.block.BlockService;
import org.whiteant.throttleon.member.MemberResponse;
import org.whiteant.throttleon.member.MemberService;
import org.whiteant.throttleon.notification.NotificationService;
import org.whiteant.throttleon.report.BannedWords;
import org.whiteant.throttleon.report.Report;
import org.whiteant.throttleon.ride.Ride;
import org.whiteant.throttleon.ride.RideRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ChatService {

    private static final int MESSAGE_LIMIT = 200;

    private final ChatMessageRepository chatMessageRepository;
    private final RideRepository rideRepository;
    private final MemberService memberService;
    private final BlockService blockService;
    private final NotificationService notificationService;
    private final Clock clock;

    /** 오래된 것부터 보여준다. 내가 차단한 사람의 메시지는 뺀다. */
    public List<ChatMessageResponse> findMessages(Long rideId, Long memberId) {
        checkOpen(rideId, memberId);
        Set<Long> blockedIds = blockService.findRelation(memberId).blockedIds();
        List<ChatMessage> messages = chatMessageRepository
                .findVisible(rideId, memberId, Report.HIDE_COUNT, Limit.of(MESSAGE_LIMIT)).reversed().stream()
                .filter(message -> !blockedIds.contains(message.getSenderId()))
                .toList();
        Map<Long, String> nicknames = memberService
                .findAll(messages.stream().map(ChatMessage::getSenderId).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(MemberResponse::id, MemberResponse::nickname));
        return messages.stream()
                .map(message -> ChatMessageResponse.of(message, nicknames.get(message.getSenderId()), memberId))
                .toList();
    }

    /** @param viewerIds 지금 대화를 보고 있어서 따로 알릴 필요가 없는 회원 */
    @Transactional
    public void send(Long rideId, ChatMessageRequest request, Long memberId, Set<Long> viewerIds) {
        Ride ride = checkOpen(rideId, memberId);
        BannedWords.check(request.text());
        chatMessageRepository.save(
                new ChatMessage(rideId, memberId, request.text().strip(), LocalDateTime.now(clock)));
        // 보낸 사람을 차단한 회원에게는 메시지가 보이지 않으니 알리지도 않는다.
        Set<Long> blockerIds = blockService.findRelation(memberId).blockerIds();
        notificationService.sendChat(ride, ride.getMemberIds().stream()
                .filter(id -> !id.equals(memberId) && !viewerIds.contains(id) && !blockerIds.contains(id))
                .toList());
    }

    /** 참여 중인 사람만, 출발하고 하루가 지나기 전까지 쓸 수 있다. */
    public Ride checkOpen(Long rideId, Long memberId) {
        Ride ride = rideRepository.findById(rideId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "찾으시는 벙이 없어요."));
        if (!ride.isJoinedBy(memberId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "참여한 벙에서만 이야기할 수 있어요.");
        }
        if (!ride.isChatOpen(LocalDateTime.now(clock))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "출발하고 하루가 지나 대화가 닫혔어요.");
        }
        return ride;
    }
}
