package org.whiteant.throttleon.chat;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalTime;

public record ChatMessageResponse(
        Long id,
        String nickname,
        String text,
        LocalDate sentDate,
        @JsonFormat(pattern = "HH:mm") LocalTime sentTime,
        boolean isMine
) {

    static ChatMessageResponse of(ChatMessage message, String nickname, Long viewerId) {
        return new ChatMessageResponse(message.getId(), nickname, message.getText(),
                message.getSentAt().toLocalDate(), message.getSentAt().toLocalTime(),
                message.getSenderId().equals(viewerId));
    }
}
