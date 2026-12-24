import { Link, useLocalSearchParams, useRouter } from 'expo-router';
import { useEffect, useRef, useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';

import { finishLogin, getMe, safePath } from '@/api/auth';
import { ApiError } from '@/api/client';
import { colors, font, fontSize } from '@/theme';

export default function LoginCallbackScreen() {
  const router = useRouter();
  const { code } = useLocalSearchParams<{ code?: string }>();
  const [error, setError] = useState(code ? '' : '로그인하지 못했어요.');
  const started = useRef(false);

  useEffect(() => {
    // 코드는 한 번만 쓸 수 있어서 두 번 실행되지 않게 막는다.
    if (!code || started.current) return;
    started.current = true;

    const finish = async () => {
      const returnTo = await finishLogin(code);
      const me = await getMe();
      // 로그인 전에 보던 화면이 뒤에 남아 있으면 그 화면으로 돌아간다.
      if (me.nickname) router.dismissTo(safePath(returnTo));
      else router.replace({ pathname: '/profile', params: { returnTo } });
    };
    finish().catch((e) => {
      const suspended = e instanceof ApiError && e.status === 403;
      setError(suspended ? e.message : '로그인하지 못했어요.');
    });
  }, [code, router]);

  return (
    <View style={styles.content}>
      <Text style={styles.text}>{error || '로그인하고 있어요.'}</Text>
      {error !== '' && (
        <Link href="/login" replace style={styles.link}>
          다시 로그인하기
        </Link>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  content: { padding: 20, gap: 8 },
  text: { color: colors.text, fontFamily: font.regular, fontSize: fontSize.body },
  link: {
    color: colors.accent,
    fontFamily: font.medium,
    fontSize: fontSize.body,
    paddingVertical: 14,
  },
});
