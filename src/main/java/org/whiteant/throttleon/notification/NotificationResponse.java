package org.whiteant.throttleon.notification;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalTime;

/** @param path 누르면 열 앱 화면 */
public record NotificationResponse(
        Long id,
        String title,
        String text,
        String path,
        LocalDate sentDate,
        @JsonFormat(pattern = "HH:mm") LocalTime sentTime,
        boolean isRead
) {

    static NotificationResponse of(Notification notification) {
        return new NotificationResponse(notification.getId(), notification.getTitle(), notification.getText(),
                path(notification.getKind(), notification.getRideId()),
                notification.getCreatedAt().toLocalDate(), notification.getCreatedAt().toLocalTime(),
                notification.getReadAt() != null);
    }

    static String path(NotificationKind kind, Long rideId) {
        return "/rides/" + rideId + (kind == NotificationKind.CHAT ? "/chat" : "");
    }
}
