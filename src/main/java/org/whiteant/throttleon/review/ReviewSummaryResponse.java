package org.whiteant.throttleon.review;

import java.util.List;

/** 받은 평가 모음. 누가 남겼는지는 담지 않는다. */
public record ReviewSummaryResponse(long count, Double punctuality, Double safety, Double manner,
                                    List<ReviewCommentResponse> comments) {
}
