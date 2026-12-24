import AsyncStorage from '@react-native-async-storage/async-storage';
import * as Crypto from 'expo-crypto';
import type { Href } from 'expo-router';

import { ApiError, baseUrl, clearToken, request, saveToken } from '@/api/client';

export type Me = { id: number; nickname: string | null; bike: string | null; intro: string };

const PENDING_KEY = 'pendingLogin';

// 로그인 후 돌아갈 곳은 앱 안의 경로만 허용한다.
export function safePath(path?: string): Href {
  return (path && /^\/(?![/\\])/.test(path) ? path : '/') as Href;
}

/** 카카오 로그인을 시작한다. 지금은 웹만 지원한다. */
export async function startWebLogin(returnTo?: string) {
  const verifier = Array.from(Crypto.getRandomBytes(32), (b) =>
    b.toString(16).padStart(2, '0'),
  ).join('');
  const digest = await Crypto.digestStringAsync(Crypto.CryptoDigestAlgorithm.SHA256, verifier, {
    encoding: Crypto.CryptoEncoding.BASE64,
  });
  const challenge = digest.replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
  await AsyncStorage.setItem(PENDING_KEY, JSON.stringify({ verifier, returnTo }));

  const query = new URLSearchParams({
    challenge,
    redirectUri: `${window.location.origin}/login/callback`,
  });
  window.location.assign(`${baseUrl}/login/start?${query}`);
}

/** 카카오에서 돌아온 코드를 토큰으로 바꾸고, 돌아갈 경로를 알려준다. */
export async function finishLogin(code: string): Promise<string | undefined> {
  const pending = await AsyncStorage.getItem(PENDING_KEY);
  await AsyncStorage.removeItem(PENDING_KEY);
  if (!pending) throw new Error('시작한 로그인이 없습니다.');

  const { verifier, returnTo } = JSON.parse(pending);
  const { token } = await request<{ token: string }>('/auth/token', {
    method: 'POST',
    body: { code, verifier },
  });
  await saveToken(token);
  return returnTo;
}

export function getMe() {
  return request<Me>('/me');
}

export function updateMe(profile: { nickname: string; bike: string; intro: string }) {
  return request<Me>('/me', { method: 'PUT', body: profile });
}

export async function logout() {
  await request<void>('/auth/token', { method: 'DELETE' });
  await clearToken();
}

/** 로그인이나 프로필이 필요해서 난 오류면 가야 할 화면을 알려준다. */
export function loginStep(error: unknown, returnTo: string): Href | null {
  if (!(error instanceof ApiError)) return null;
  if (error.status === 401) return { pathname: '/login', params: { returnTo } };
  if (error.status === 403) return { pathname: '/profile', params: { returnTo } };
  return null;
}
