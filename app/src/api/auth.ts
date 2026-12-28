import AsyncStorage from '@react-native-async-storage/async-storage';
import * as Crypto from 'expo-crypto';
import * as Linking from 'expo-linking';
import type { Href } from 'expo-router';
import * as WebBrowser from 'expo-web-browser';
import { Platform } from 'react-native';

import { ApiError, baseUrl, request } from '@/api/client';
import { registerPush } from '@/api/push';
import { clearToken, saveToken } from '@/api/token';

export type Me = { id: number; nickname: string | null; bike: string | null; intro: string; isAdmin: boolean };

const PENDING_KEY = 'pendingLogin';

// 로그인 후 돌아갈 곳은 앱 안의 경로만 허용한다.
export function safePath(path?: string): Href {
  return (path && /^\/(?![/\\])/.test(path) ? path : '/') as Href;
}

/**
 * 카카오 로그인을 시작한다. 끝나면 /login/callback 화면이 열린다.
 * iOS만 그 화면이 저절로 열리지 않아서, 열어야 할 경로를 돌려준다.
 */
export async function startLogin(returnTo?: string): Promise<Href | null> {
  const verifier = Array.from(Crypto.getRandomBytes(32), (b) =>
    b.toString(16).padStart(2, '0'),
  ).join('');
  const digest = await Crypto.digestStringAsync(Crypto.CryptoDigestAlgorithm.SHA256, verifier, {
    encoding: Crypto.CryptoEncoding.BASE64,
  });
  const challenge = digest.replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
  await AsyncStorage.setItem(PENDING_KEY, JSON.stringify({ verifier, returnTo }));

  const isWeb = Platform.OS === 'web';
  const redirectUri = isWeb
    ? `${window.location.origin}/login/callback`
    : Linking.createURL('/login/callback');
  const url = `${baseUrl}/login/start?challenge=${challenge}&redirectUri=${encodeURIComponent(redirectUri)}`;

  if (isWeb) {
    window.location.assign(url);
    return null;
  }
  const result = await WebBrowser.openAuthSessionAsync(url, redirectUri);
  if (Platform.OS !== 'ios' || result.type !== 'success') return null;
  const { code } = Linking.parse(result.url).queryParams ?? {};
  return {
    pathname: '/login/callback',
    params: typeof code === 'string' ? { code } : {},
  };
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
  registerPush(false);
  return returnTo;
}

/** 카카오 없이 테스트 회원으로 로그인한다. 서버의 local 프로필에서만 된다. */
export async function devLogin(number: number) {
  const response = await fetch(`${baseUrl}/api/dev/login/${number}`, { method: 'POST' });
  if (!response.ok) throw new ApiError(response.status, '');
  const { token } = await response.json();
  await saveToken(token);
  registerPush(false);
}

export function getMe() {
  return request<Me>('/me');
}

export function updateMe(profile: { nickname: string; bike: string; intro: string }) {
  return request<void>('/me', { method: 'PUT', body: profile });
}

export async function logout() {
  await request<void>('/auth/token', { method: 'DELETE' });
  await clearToken();
}

export async function withdraw() {
  await request<void>('/me', { method: 'DELETE' });
  await clearToken();
}

/** 로그인이나 프로필이 필요해서 난 오류면 가야 할 화면을 알려준다. */
export function loginStep(error: unknown, returnTo: string): Href | null {
  if (!(error instanceof ApiError)) return null;
  if (error.status === 401) return { pathname: '/login', params: { returnTo } };
  if (error.status === 403) return { pathname: '/profile', params: { returnTo } };
  return null;
}
