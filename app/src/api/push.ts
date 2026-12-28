import { isRunningInExpoGo } from 'expo';
import Constants from 'expo-constants';
import { Platform } from 'react-native';

import { request } from '@/api/client';
import { loadToken } from '@/api/token';

// 웹과 Expo Go는 푸시를 받을 수 없다. Expo Go에서는 불러오기만 해도 오류가 나서 필요할 때만 불러온다.
const isSupported = Platform.OS !== 'web' && !isRunningInExpoGo();
const loadModule = () => import('expo-notifications');

/**
 * 이 기기로 푸시를 받게 한다. 알림 권한은 askPermission일 때만 묻는다.
 * 푸시를 못 받아도 알림 목록은 볼 수 있어서 실패해도 알리지 않는다.
 */
export async function registerPush(askPermission: boolean) {
  const projectId = Constants.expoConfig?.extra?.eas?.projectId;
  if (!isSupported || !projectId) return;

  try {
    if (!(await loadToken())) return;
    const Notifications = await loadModule();
    // Android는 채널이 있어야 권한을 물을 수 있다.
    if (Platform.OS === 'android') {
      await Notifications.setNotificationChannelAsync('default', {
        name: '벙 알림',
        importance: Notifications.AndroidImportance.HIGH,
      });
    }
    let { granted } = await Notifications.getPermissionsAsync();
    if (!granted && askPermission) {
      ({ granted } = await Notifications.requestPermissionsAsync());
    }
    if (!granted) return;

    const { data: pushToken } = await Notifications.getExpoPushTokenAsync({ projectId });
    await request<void>('/auth/token/push', { method: 'PUT', body: { pushToken } });
  } catch (e) {
    console.warn('푸시를 등록하지 못했어요.', e);
  }
}

/** 푸시를 누르면 onOpen에 열 경로를 넘긴다. 돌려준 함수를 부르면 그만둔다. */
export function watchPushTaps(onOpen: (path: string) => void) {
  if (!isSupported) return () => {};

  let stopped = false;
  let remove = () => {};
  loadModule()
    .then(async (Notifications) => {
      if (stopped) return;
      // 앱을 보고 있을 때 온 푸시도 보여준다.
      Notifications.setNotificationHandler({
        handleNotification: async () => ({
          shouldPlaySound: false,
          shouldSetBadge: false,
          shouldShowBanner: true,
          shouldShowList: true,
        }),
      });
      type Response = Awaited<ReturnType<typeof Notifications.getLastNotificationResponseAsync>>;
      let openedId = '';
      const open = (response: Response) => {
        if (stopped || !response) return;
        const { identifier, content } = response.notification.request;
        // 꺼진 앱을 푸시로 열면 두 번 전달될 수 있다.
        if (identifier === openedId) return;
        openedId = identifier;
        Notifications.clearLastNotificationResponseAsync().catch(() => {});
        if (typeof content.data?.path === 'string') onOpen(content.data.path);
      };
      const subscription = Notifications.addNotificationResponseReceivedListener(open);
      remove = () => subscription.remove();
      open(await Notifications.getLastNotificationResponseAsync());
    })
    .catch((e) => console.warn('푸시를 준비하지 못했어요.', e));

  return () => {
    stopped = true;
    remove();
  };
}
