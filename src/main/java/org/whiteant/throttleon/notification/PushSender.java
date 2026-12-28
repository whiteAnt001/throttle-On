package org.whiteant.throttleon.notification;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.whiteant.throttleon.auth.AuthService;

import java.time.Duration;
import java.util.Map;

/** Expo를 거쳐 폰으로 보낸다. 실패해도 알림 목록에는 남아 있으므로 다시 보내지 않는다. */
@Slf4j
@Component
public class PushSender {

    private static final Duration TIMEOUT = Duration.ofSeconds(5);
    private static final String UNREGISTERED = "DeviceNotRegistered";

    private final AuthService authService;
    private final RestClient restClient;

    private record PushResponse(Ticket data) {
    }

    private record Ticket(String status, String message, Details details) {
    }

    private record Details(String error) {
    }

    public PushSender(AuthService authService,
                      @Value("${app.push-url:https://exp.host/--/api/v2/push/send}") String pushUrl) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory();
        requestFactory.setReadTimeout(TIMEOUT);
        this.authService = authService;
        this.restClient = RestClient.builder().baseUrl(pushUrl).requestFactory(requestFactory).build();
    }

    @Async
    @TransactionalEventListener
    public void send(PushEvent event) {
        // 한 번에 묶어 보내면 잘못된 기기 하나 때문에 모두 실패할 수 있어 하나씩 보낸다.
        authService.findPushTokens(event.memberIds()).forEach(pushToken -> send(pushToken, event));
    }

    private void send(String pushToken, PushEvent event) {
        try {
            PushResponse response = restClient.post()
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "to", pushToken,
                            "title", event.title(),
                            "body", event.text(),
                            "sound", "default",
                            "channelId", "default",
                            "data", Map.of("path", event.path())))
                    .retrieve()
                    .body(PushResponse.class);
            Ticket ticket = response == null ? null : response.data();
            if (ticket == null || "ok".equals(ticket.status())) {
                return;
            }
            log.warn("푸시를 보내지 못함: {}", ticket.message());
            // 앱을 지운 기기라 더 보내지 않는다.
            if (ticket.details() != null && UNREGISTERED.equals(ticket.details().error())) {
                authService.removePushToken(pushToken);
            }
        } catch (RestClientException e) {
            log.warn("푸시를 보내지 못함: {}", e.getMessage());
        }
    }
}
