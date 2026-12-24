import Constants from 'expo-constants';

import { clearToken, loadToken } from '@/api/token';

// 개발 중에는 Expo를 띄운 PC에서 Spring도 같이 돈다고 본다.
const devHost = Constants.expoConfig?.hostUri?.split(':')[0] ?? 'localhost';
export const baseUrl = process.env.EXPO_PUBLIC_API_URL ?? `http://${devHost}:8080`;

export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
  ) {
    super(message);
  }
}

/** 욕설이 들어 있어 저장하지 못했으면 서버의 안내를, 아니면 기본 문구를 쓴다. */
export function saveError(error: unknown, fallback: string) {
  return error instanceof ApiError && error.status === 422 ? error.message : fallback;
}

type Init = { method: 'POST' | 'PUT' | 'DELETE'; body?: unknown };

export async function request<T>(path: string, init?: Init): Promise<T> {
  const token = await loadToken();
  const response = await fetch(`${baseUrl}/api/v1${path}`, {
    method: init?.method,
    headers: {
      ...(init?.body !== undefined && { 'Content-Type': 'application/json' }),
      ...(token && { Authorization: `Bearer ${token}` }),
    },
    body: init?.body === undefined ? undefined : JSON.stringify(init.body),
  });
  if (!response.ok) {
    if (response.status === 401) await clearToken();
    const problem = await response.json().catch(() => null);
    throw new ApiError(response.status, problem?.detail ?? '');
  }
  return response.status === 204 ? (undefined as T) : response.json();
}
