import { request } from '@/api/client';

export const reasons = [
  '욕설이나 비방',
  '허위 내용',
  '위험한 운전',
  '성희롱',
  '광고',
  '기타',
] as const;
export type Reason = (typeof reasons)[number];

export type ReportTarget = 'REVIEW' | 'MEMBER' | 'RIDE' | 'MESSAGE';

type NewReport = { targetType: ReportTarget; targetId: number; reason: Reason; detail: string };

export function createReport(report: NewReport) {
  return request<void>('/reports', { method: 'POST', body: report });
}
