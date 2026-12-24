package org.whiteant.throttleon.review;

/**
 * @param reviewId 내가 남긴 평가. 아직 남기지 않았으면 null
 * @param comment  내가 남긴 한줄평
 */
public record ReviewTargetResponse(Long memberId, String nickname, String bike, boolean isReviewed,
                                   Long reviewId, String comment) {
}
