import AsyncStorage from '@react-native-async-storage/async-storage';
import Constants from 'expo-constants';

// 개발 중에는 Expo를 띄운 PC에서 Spring도 같이 돈다고 본다.
const devHost = Constants.expoConfig?.hostUri?.split(':')[0] ?? 'localhost';
export const baseUrl = process.env.EXPO_PUBLIC_API_URL ?? `http://${devHost}:8080`;

const TOKEN_KEY = 'token';

export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
  ) {
    super(message);
  }
}

export function saveToken(token: string) {
  return AsyncStorage.setItem(TOKEN_KEY, token);
}

export function clearToken() {
  return AsyncStorage.removeItem(TOKEN_KEY);
}

type Init = { method: 'POST' | 'PUT' | 'DELETE'; body?: unknown };

export async function request<T>(path: string, init?: Init): Promise<T> {
  const token = await AsyncStorage.getItem(TOKEN_KEY);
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
