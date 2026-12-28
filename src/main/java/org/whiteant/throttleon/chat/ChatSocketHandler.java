package org.whiteant.throttleon.chat;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.whiteant.throttleon.auth.AuthService;
import org.whiteant.throttleon.notification.NotificationService;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 새 메시지가 있다는 신호만 보낸다. 내용은 앱이 API로 가져가므로 참여, 차단, 신고 여부를 매번 다시 확인한다.
 * 브라우저는 WebSocket에 헤더를 넣을 수 없어서, 연결한 뒤 첫 메시지로 토큰을 받는다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChatSocketHandler extends TextWebSocketHandler {

    private static final TextMessage CHANGED = new TextMessage("changed");
    private static final int SEND_TIME_LIMIT_MS = 5_000;
    private static final int BUFFER_SIZE_LIMIT = 1_024;

    private final AuthService authService;
    private final ChatService chatService;
    private final NotificationService notificationService;
    private final JsonMapper jsonMapper;

    /** 세션 ID별로 보고 있는 벙 */
    private final Map<String, Viewer> viewers = new ConcurrentHashMap<>();

    private record Viewer(Long rideId, Long memberId, WebSocketSession session) {
    }

    record EnterRequest(String token, Long rideId) {
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
        Long memberId = findEnteringMemberId(message);
        if (memberId == null) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }
        Long rideId = jsonMapper.readValue(message.getPayload(), EnterRequest.class).rideId();
        Viewer viewer = new Viewer(rideId, memberId,
                new ConcurrentWebSocketSessionDecorator(session, SEND_TIME_LIMIT_MS, BUFFER_SIZE_LIMIT));
        viewers.put(session.getId(), viewer);
        notificationService.readChat(memberId, rideId);
        // 연결하는 사이에 온 메시지를 놓치지 않게 한 번 불러오게 한다.
        notifyChanged(viewer);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        viewers.remove(session.getId());
    }

    public Set<Long> findViewerIds(Long rideId) {
        return viewers.values().stream()
                .filter(viewer -> viewer.rideId().equals(rideId))
                .map(Viewer::memberId)
                .collect(Collectors.toSet());
    }

    public void notifyChanged(Long rideId) {
        viewers.values().stream()
                .filter(viewer -> viewer.rideId().equals(rideId))
                .forEach(this::notifyChanged);
    }

    private void notifyChanged(Viewer viewer) {
        try {
            viewer.session().sendMessage(CHANGED);
        } catch (IOException | RuntimeException e) {
            // 한 사람의 연결이 끊겨도 나머지에게는 보내야 한다. 끊긴 앱은 다시 연결하면서 불러온다.
            log.debug("채팅 신호를 보내지 못함: {}", e.getMessage());
        }
    }

    /** 들어올 수 없으면 null */
    private Long findEnteringMemberId(TextMessage message) {
        try {
            EnterRequest request = jsonMapper.readValue(message.getPayload(), EnterRequest.class);
            if (request.token() == null || request.rideId() == null) {
                return null;
            }
            Long memberId = authService.findMemberId(request.token()).orElse(null);
            if (memberId == null) {
                return null;
            }
            chatService.checkOpen(request.rideId(), memberId);
            return memberId;
        } catch (JacksonException | ResponseStatusException e) {
            return null;
        }
    }
}
