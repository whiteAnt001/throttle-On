import { request } from '@/api/client';
import type { Kind } from '@/api/rides';

export const criteria = [
  { key: 'punctuality', label: '약속 시간' },
  { key: 'safety', label: '안전 운전' },
  { key: 'manner', label: '매너' },
] as const;
export type Scores = Record<(typeof criteria)[number]['key'], number>;

export type ReviewTarget = {
  memberId: number;
  nickname: string;
  bike: string;
  isReviewed: boolean;
};

export type NewReview = Scores & { revieweeId: number; comment: string };

export type ReviewSummary = { count: number; comments: string[] } & {
  [K in keyof Scores]: number | null; // 받은 평가가 없으면 null
};

export type PastRide = {
  id: number;
  kind: Kind;
  destination: string;
  departureDate: string;
  canReview: boolean;
};

export function getPastRides() {
  return request<PastRide[]>('/me/past-rides');
}

export function getReviewTargets(rideId: number) {
  return request<ReviewTarget[]>(`/rides/${rideId}/review-targets`);
}

export function createReview(rideId: number, review: NewReview) {
  return request<void>(`/rides/${rideId}/reviews`, { method: 'POST', body: review });
}

export function getMemberReviews(memberId: number) {
  return request<ReviewSummary>(`/members/${memberId}/reviews`);
}

export function getHostReviews(rideId: number) {
  return request<ReviewSummary>(`/rides/${rideId}/host-reviews`);
}
