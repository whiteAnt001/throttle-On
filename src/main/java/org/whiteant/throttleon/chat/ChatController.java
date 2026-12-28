package org.whiteant.throttleon.chat;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/rides/{rideId}/messages")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;
    private final ChatSocketHandler chatSocketHandler;

    @GetMapping
    public List<ChatMessageResponse> findMessages(@PathVariable Long rideId, @AuthenticationPrincipal Long memberId) {
        return chatService.findMessages(rideId, memberId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void send(@PathVariable Long rideId, @Valid @RequestBody ChatMessageRequest request,
                     @AuthenticationPrincipal Long memberId) {
        chatService.send(rideId, request, memberId, chatSocketHandler.findViewerIds(rideId));
        // 저장이 끝난 뒤에 알려야 받은 쪽에서 새 메시지를 볼 수 있다.
        chatSocketHandler.notifyChanged(rideId);
    }
}
