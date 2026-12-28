import { request } from '@/api/client';

export type Notification = {
  id: number;
  title: string; // 벙의 목적지
  text: string;
  path: string; // 누르면 열 화면
  sentDate: string; // yyyy-MM-dd
  sentTime: string; // HH:mm
  isRead: boolean;
};

/** 최근 것부터 */
export function getNotifications() {
  return request<Notification[]>('/me/notifications');
}

/** 화면에 보인 마지막 알림까지 읽음으로 바꾼다. */
export function readNotifications(lastId: number) {
  return request<void>(`/me/notifications/read?lastId=${lastId}`, { method: 'PUT' });
}
