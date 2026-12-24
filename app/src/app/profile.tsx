import { Link, useLocalSearchParams, useRouter } from 'expo-router';
import { useEffect, useState } from 'react';
import { Pressable, ScrollView, StyleSheet, Text, TextInput, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import { getMe, loginStep, logout, safePath, updateMe, type Me } from '@/api/auth';
import { saveError } from '@/api/client';
import { BlockedMembers } from '@/components/blocked-members';
import { PastRides } from '@/components/past-rides';
import { UpcomingRides } from '@/components/upcoming-rides';
import { WithdrawButton } from '@/components/withdraw-button';
import { colors, font, fontSize, radius } from '@/theme';

export default function ProfileScreen() {
  const router = useRouter();
  const { returnTo } = useLocalSearchParams<{ returnTo?: string }>();
  const [me, setMe] = useState<Me>();
  const [nickname, setNickname] = useState('');
  const [bike, setBike] = useState('');
  const [intro, setIntro] = useState('');
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    getMe()
      .then((loaded) => {
        setMe(loaded);
        setNickname(loaded.nickname ?? '');
        setBike(loaded.bike ?? '');
        setIntro(loaded.intro);
      })
      .catch((e) => {
        const step = loginStep(e, '/profile');
        if (step) router.replace(step);
        else setError('프로필을 불러오지 못했어요. 잠시 후 다시 열어주세요.');
      });
  }, [router]);

  const save = async () => {
    if (!nickname.trim()) return setError('닉네임을 적어주세요.');
    if (!bike.trim()) return setError('바이크를 적어주세요.');

    setError('');
    setSaving(true);
    try {
      await updateMe({ nickname: nickname.trim(), bike: bike.trim(), intro: intro.trim() });
      router.dismissTo(safePath(returnTo));
    } catch (e) {
      const step = loginStep(e, '/profile');
      if (step) return router.replace(step);
      setError(saveError(e, '저장하지 못했어요. 잠시 후 다시 시도해 주세요.'));
      setSaving(false);
    }
  };

  const leave = () =>
    logout()
      .then(() => router.replace('/'))
      .catch(() => setError('로그아웃하지 못했어요. 잠시 후 다시 시도해 주세요.'));

  return (
    <SafeAreaView style={styles.screen} edges={['bottom']}>
      <ScrollView
        contentContainerStyle={styles.content}
        keyboardShouldPersistTaps="handled"
        automaticallyAdjustKeyboardInsets>
        {me && (
          <>
            <Text style={styles.greeting}>
              {me.nickname ? '내 프로필' : '어떻게 불러드릴까요'}
            </Text>
            <View style={styles.field}>
              <Text style={styles.label}>닉네임</Text>
              <TextInput
                accessibilityLabel="닉네임"
                value={nickname}
                onChangeText={setNickname}
                placeholder="예: 밤바리"
                placeholderTextColor={colors.textSub}
                maxLength={12}
                style={styles.input}
              />
            </View>
            <View style={styles.field}>
              <Text style={styles.label}>바이크</Text>
              <TextInput
                accessibilityLabel="바이크"
                value={bike}
                onChangeText={setBike}
                placeholder="예: 트라이엄프 T100"
                placeholderTextColor={colors.textSub}
                maxLength={30}
                style={styles.input}
              />
            </View>
            <View style={styles.field}>
              <Text style={styles.label}>한 줄 소개 (선택)</Text>
              <TextInput
                accessibilityLabel="한 줄 소개"
                value={intro}
                onChangeText={setIntro}
                placeholder="예: 주말 저녁에 천천히 다녀요"
                placeholderTextColor={colors.textSub}
                maxLength={60}
                style={styles.input}
              />
            </View>
          </>
        )}
        {error !== '' && (
          <Text accessibilityRole="alert" style={styles.error}>
            {error}
          </Text>
        )}
        {me && (
          <View style={styles.field}>
            <Pressable
              accessibilityRole="button"
              disabled={saving}
              onPress={save}
              style={({ pressed }) => [styles.button, (pressed || saving) && styles.pressed]}>
              <Text style={styles.buttonText}>저장하기</Text>
            </Pressable>
            {me.nickname && (
              <Link href={{ pathname: '/members/[id]', params: { id: me.id } }} asChild>
                <Pressable style={styles.logout}>
                  <Text style={styles.previewText}>다른 사람에게 보이는 프로필</Text>
                </Pressable>
              </Link>
            )}
          </View>
        )}
        {me?.nickname && <UpcomingRides />}
        {me?.nickname && <PastRides />}
        {me?.nickname && <BlockedMembers />}
        {me && (
          <View>
            {me.isAdmin && (
              <Link href="/admin" asChild>
                <Pressable style={styles.logout}>
                  <Text style={styles.previewText}>운영자 화면</Text>
                </Pressable>
              </Link>
            )}
            <Pressable accessibilityRole="button" onPress={leave} style={styles.logout}>
              <Text style={styles.logoutText}>로그아웃</Text>
            </Pressable>
            <WithdrawButton onDone={() => router.replace('/')} />
          </View>
        )}
      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: colors.background },
  content: {
    width: '100%',
    maxWidth: 600,
    alignSelf: 'center',
    paddingHorizontal: 20,
    paddingTop: 8,
    paddingBottom: 24,
    gap: 24,
  },
  greeting: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.greeting },
  field: { gap: 10 },
  label: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.small },
  input: {
    minHeight: 56,
    paddingHorizontal: 18,
    paddingVertical: 16,
    borderRadius: radius,
    backgroundColor: colors.card,
    color: colors.text,
    fontFamily: font.regular,
    fontSize: fontSize.body,
  },
  error: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.body },
  button: {
    minHeight: 56,
    alignItems: 'center',
    justifyContent: 'center',
    borderRadius: radius,
    backgroundColor: colors.accent,
  },
  buttonText: { color: colors.onAccent, fontFamily: font.medium, fontSize: fontSize.body },
  logout: { minHeight: 48, alignItems: 'center', justifyContent: 'center' },
  previewText: { color: colors.accent, fontFamily: font.medium, fontSize: fontSize.body },
  logoutText: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.body },
  pressed: { opacity: 0.6 },
});
