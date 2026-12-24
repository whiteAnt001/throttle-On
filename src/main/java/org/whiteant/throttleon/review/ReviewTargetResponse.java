package org.whiteant.throttleon.review;

public record ReviewTargetResponse(Long memberId, String nickname, String bike, boolean isReviewed) {
}
