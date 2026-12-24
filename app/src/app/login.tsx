import { useLocalSearchParams } from 'expo-router';
import { useState } from 'react';
import { Platform, Pressable, StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import { startWebLogin } from '@/api/auth';
import { colors, font, fontSize, radius } from '@/theme';

export default function LoginScreen() {
  const { returnTo } = useLocalSearchParams<{ returnTo?: string }>();
  const [error, setError] = useState('');

  const login = () => {
    if (Platform.OS !== 'web') return setError('폰 로그인은 아직 준비 중이에요.');
    setError('');
    startWebLogin(returnTo).catch(() => setError('로그인을 시작하지 못했어요. 다시 시도해 주세요.'));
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
  pressed: { opacity: 0.6 },
});
