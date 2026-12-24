import { request } from '@/api/client';

export type Member = { id: number; nickname: string; bike: string; intro: string };

export function getMember(id: number) {
  return request<Member>(`/members/${id}`);
}

export function getBlocks() {
  return request<Member[]>('/me/blocks');
}

export function blockMember(id: number) {
  return request<void>(`/me/blocks/${id}`, { method: 'PUT' });
}

export function unblockMember(id: number) {
  return request<void>(`/me/blocks/${id}`, { method: 'DELETE' });
}
