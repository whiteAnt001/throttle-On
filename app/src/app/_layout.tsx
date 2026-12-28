import { useFonts } from 'expo-font';
import { router, Stack } from 'expo-router';
import { StatusBar } from 'expo-status-bar';
import { useEffect } from 'react';

import { safePath } from '@/api/auth';
import { registerPush, watchPushTaps } from '@/api/push';
import { colors } from '@/theme';

// 상세 주소로 바로 들어와도 뒤로 가면 홈이 나오게 한다.
export const unstable_settings = { anchor: 'index' };

export default function RootLayout() {
  const [loaded, error] = useFonts({
    'Pretendard-Regular': require('@/assets/fonts/Pretendard-Regular.otf'),
    'Pretendard-Medium': require('@/assets/fonts/Pretendard-Medium.otf'),
  });
  const ready = loaded || error !== null;

  useEffect(() => {
    // 화면이 뜨기 전에는 이동할 수 없다.
    if (!ready) return;
    registerPush(false);
    return watchPushTaps((path) => router.push(safePath(path)));
  }, [ready]);

  if (!ready) return null;

  return (
    <>
      <StatusBar style="dark" />
      <Stack
        screenOptions={{
          title: '',
          headerStyle: { backgroundColor: colors.background },
          headerTintColor: colors.text,
          headerShadowVisible: false,
          headerBackButtonDisplayMode: 'minimal',
          contentStyle: { backgroundColor: colors.background },
        }}>
        <Stack.Screen name="index" options={{ headerShown: false }} />
      </Stack>
    </>
  );
}
