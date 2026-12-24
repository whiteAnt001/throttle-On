import { request } from '@/api/client';
import type { Member } from '@/api/members';
import type { Reason, ReportTarget } from '@/api/reports';

export type Reported = {
  targetType: ReportTarget;
  targetId: number;
  content: string;
  ownerId: number;
  ownerNickname: string | null;
  isOwnerSuspended: boolean;
  canTakeDown: boolean;
  reasons: { reason: Reason; detail: string }[];
};

export type AdminAction = 'DISMISS' | 'TAKE_DOWN' | 'SUSPEND';

export function getReported() {
  return request<Reported[]>('/admin/reports');
}

export function resolveReport({ targetType, targetId }: Reported, action: AdminAction) {
  return request<void>('/admin/reports/resolve', {
    method: 'POST',
    body: { targetType, targetId, action },
  });
}

export function getSuspended() {
  return request<Member[]>('/admin/suspended-members');
}

export function unsuspend(memberId: number) {
  return request<void>(`/admin/suspended-members/${memberId}`, { method: 'DELETE' });
}
