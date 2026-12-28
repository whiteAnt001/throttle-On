import { AppState } from 'react-native';

import { baseUrl, request } from '@/api/client';
import { loadToken } from '@/api/token';

export type ChatMessage = {
  id: number;
  nickname: string;
  text: string;
  sentDate: string; // yyyy-MM-dd
  sentTime: string; // HH:mm
  isMine: boolean;
};

const RECONNECT_MS = 3000;
const REFUSED = 1008; // 참여하지 않았거나 대화가 닫혀서 서버가 끊은 경우

export function getMessages(rideId: number) {
  return request<ChatMessage[]>(`/rides/${rideId}/messages`);
}

export function sendMessage(rideId: number, text: string) {
  return request<void>(`/rides/${rideId}/messages`, { method: 'POST', body: { text } });
}

/**
 * 새 메시지가 있을 때마다 onChanged를 부른다. 끊기면 다시 연결한다.
 * 앱을 내리면 연결을 끊어서, 보고 있지 않을 때 온 메시지는 알림으로 받게 한다.
 * 돌려준 함수를 부르면 연결을 끝낸다.
 */
export function watchMessages(rideId: number, onChanged: () => void) {
  let socket: WebSocket | undefined;
  let timer: ReturnType<typeof setTimeout> | undefined;
  let stopped = false;
  let paused = false;

  const connect = () => {
    const current = new WebSocket(`${baseUrl.replace(/^http/, 'ws')}/ws/chat`);
    socket = current;
    current.onopen = async () => {
      const token = await loadToken();
      if (!stopped) current.send(JSON.stringify({ token, rideId }));
    };
    current.onmessage = () => {
      if (!stopped) onChanged();
    };
    current.onclose = ({ code }) => {
      if (stopped || paused || socket !== current) return;
      // 왜 끊겼는지는 메시지를 다시 불러오면 서버가 알려준다.
      if (code === REFUSED) onChanged();
      else timer = setTimeout(connect, RECONNECT_MS);
    };
  };
  connect();

  const appState = AppState.addEventListener('change', (state) => {
    if (state === 'background') {
      paused = true;
      clearTimeout(timer);
      socket?.close();
    } else if (state === 'active' && paused) {
      paused = false;
      connect();
    }
  });

  return () => {
    stopped = true;
    appState.remove();
    clearTimeout(timer);
    socket?.close();
  };
}
