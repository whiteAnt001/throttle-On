import { useLocalSearchParams, useRouter } from 'expo-router';
import { useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import { devLogin, safePath, startLogin } from '@/api/auth';
import { ApiError } from '@/api/client';
import { colors, font, fontSize, radius } from '@/theme';

export default function LoginScreen() {
  const router = useRouter();
  const { returnTo } = useLocalSearchParams<{ returnTo?: string }>();
  const [error, setError] = useState('');

  const login = () => {
    setError('');
    startLogin(returnTo)
      .then((next) => {
        if (next) router.replace(next);
      })
      .catch(() => setError('로그인을 시작하지 못했어요. 다시 시도해 주세요.'));
  };

  const loginAsTester = (number: number) => {
    setError('');
    devLogin(number)
      .then(() => router.dismissTo(safePath(returnTo)))
      .catch((e) => {
        const suspended = e instanceof ApiError && e.status === 403;
        setError(
          suspended
            ? '이용이 정지된 계정이에요.'
            : '테스트 로그인에 실패했어요. 서버가 local로 켜져 있는지 봐주세요.',
        );
      });
  };

  return (
    <SafeAreaView style={styles.screen} edges={['bottom']}>
      <View style={styles.content}>
        <Text style={styles.greeting}>같이 타려면 로그인이 필요해요</Text>
        <Text style={styles.sub}>카카오에서는 회원번호만 받아요.</Text>
      </View>
      <View style={styles.footer}>
        {error !== '' && (
          <Text accessibilityRole="alert" style={styles.error}>
            {error}
          </Text>
        )}
        <Pressable
          accessibilityRole="button"
          onPress={login}
          style={({ pressed }) => [styles.button, pressed && styles.pressed]}>
          <Text style={styles.buttonText}>카카오로 로그인</Text>
        </Pressable>
        {__DEV__ && (
          <View style={styles.testers}>
            {[1, 2, 3, 4, 5].map((number) => (
              <Pressable
                key={number}
                accessibilityRole="button"
                onPress={() => loginAsTester(number)}
                style={({ pressed }) => [styles.tester, pressed && styles.pressed]}>
                <Text style={styles.testerText}>테스트{number}</Text>
              </Pressable>
            ))}
          </View>
        )}
      </View>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  screen: {
    flex: 1,
    width: '100%',
    maxWidth: 600,
    alignSelf: 'center',
    paddingHorizontal: 20,
    backgroundColor: colors.background,
  },
  content: { flex: 1, gap: 10, paddingTop: 8 },
  greeting: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.greeting },
  sub: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.body },
  footer: { gap: 10, paddingVertical: 12 },
  error: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.body },
  button: {
    minHeight: 56,
    alignItems: 'center',
    justifyContent: 'center',
    borderRadius: radius,
    backgroundColor: colors.accent,
  },
  buttonText: { color: colors.onAccent, fontFamily: font.medium, fontSize: fontSize.body },
  testers: { flexDirection: 'row', gap: 6 },
  tester: {
    flex: 1,
    minHeight: 48,
    alignItems: 'center',
    justifyContent: 'center',
    borderRadius: 16,
    backgroundColor: colors.card,
  },
  testerText: { color: colors.text, fontFamily: font.regular, fontSize: fontSize.small },
  pressed: { opacity: 0.6 },
});
