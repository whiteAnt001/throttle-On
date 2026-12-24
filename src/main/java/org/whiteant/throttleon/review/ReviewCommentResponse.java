package org.whiteant.throttleon.review;

/** @param isMine 보고 있는 사람이 쓴 한줄평인지. 다른 사람이 쓴 것은 누가 썼는지 알 수 없다. */
public record ReviewCommentResponse(Long id, String comment, boolean isMine) {
}
