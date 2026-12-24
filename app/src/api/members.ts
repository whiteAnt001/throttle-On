import { request } from '@/api/client';

export type Member = { id: number; nickname: string; bike: string; intro: string };

export function getMember(id: number) {
  return request<Member>(`/members/${id}`);
}
