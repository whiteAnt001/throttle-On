import { ApiError, request } from '@/api/client';
import type { Member } from '@/api/members';

export const regions = ['서울', '경기', '인천'] as const;
export type Region = (typeof regions)[number];

export const kinds = ['카페', '야경', '와인딩', '맛집'] as const;
export type Kind = (typeof kinds)[number];

export type Ride = {
  id: number;
  kind: Kind;
  region: Region; // 집결지 기준
  departureDate: string; // yyyy-MM-dd
  departureTime: string; // HH:mm
  destination: string;
  meetingPoint: string | null; // 로그인하지 않으면 null
  cc: string;
  pace: string;
  joined: number;
  capacity: number;
  isJoined: boolean;
  isDeparted: boolean;
  isCanceled: boolean;
  hasBlockedMember: boolean; // 내가 차단한 사람이 참여 중인지
  isChatOpen: boolean; // 참여 중이고 아직 대화할 수 있는지
  comment: string; // 선택 입력이라 빈 문자열일 수 있다
  hostId: number;
  hostName: string;
  hostBike: string;
};

export type NewRide = Omit<
  Ride,
  | 'id'
  | 'meetingPoint'
  | 'departureDate'
  | 'joined'
  | 'isJoined'
  | 'isDeparted'
  | 'isCanceled'
  | 'hasBlockedMember'
  | 'isChatOpen'
  | 'hostId'
  | 'hostName'
  | 'hostBike'
> & { meetingPoint: string };

export function formatDate(date: string) {
  const [year, month, day] = date.split('-').map(Number);
  const isToday = new Date().toDateString() === new Date(year, month - 1, day).toDateString();
  return isToday ? '오늘' : `${month}월 ${day}일`;
}

export function getTodayRides() {
  return request<Ride[]>('/rides');
}

/** 내가 참여한 출발 전 벙. 취소된 벙도 들어 있다. */
export function getUpcomingRides() {
  return request<Ride[]>('/me/upcoming-rides');
}

export async function getRide(id: number): Promise<Ride | null> {
  try {
    return await request<Ride>(`/rides/${id}`);
  } catch (e) {
    if (e instanceof ApiError && e.status === 404) return null;
    throw e;
  }
}

/** 여는 사람을 뺀 참여자. 로그인해야 볼 수 있다. */
export function getGuests(id: number) {
  return request<Member[]>(`/rides/${id}/guests`);
}

export function createRide(newRide: NewRide) {
  return request<Ride>('/rides', { method: 'POST', body: newRide });
}

export function joinRide(id: number) {
  return request<Ride>(`/rides/${id}/join`, { method: 'POST' });
}

export function leaveRide(id: number) {
  return request<Ride>(`/rides/${id}/join`, { method: 'DELETE' });
}

export function cancelRide(id: number) {
  return request<Ride>(`/rides/${id}`, { method: 'DELETE' });
}
