package org.whiteant.throttleon.review;

/** 평가가 없으면 평균은 null이다. */
public record ReviewAverage(long count, Double punctuality, Double safety, Double manner) {
}
