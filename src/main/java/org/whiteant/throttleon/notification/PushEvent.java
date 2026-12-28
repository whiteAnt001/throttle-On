package org.whiteant.throttleon.notification;

import java.util.List;

/** 저장이 끝난 뒤 폰으로 보낼 알림 */
public record PushEvent(List<Long> memberIds, String title, String text, String path) {
}
