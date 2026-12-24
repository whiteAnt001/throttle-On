import { useFocusEffect, useRouter } from 'expo-router';
import { useCallback, useState } from 'react';
import { Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import { getReported, getSuspended, unsuspend, type Reported } from '@/api/admin';
import { ApiError } from '@/api/client';
import type { Member } from '@/api/members';
import { ReportedCard } from '@/components/reported-card';
import { colors, font, fontSize, radius } from '@/theme';

export default function AdminScreen() {
  const router = useRouter();
  const [reported, setReported] = useState<Reported[]>();
  const [suspended, setSuspended] = useState<Member[]>([]);
  const [error, setError] = useState('');

  const load = useCallback(() => {
    Promise.all([getReported(), getSuspended()])
      .then(([loadedReported, loadedSuspended]) => {
        setError('');
        setReported(loadedReported);
        setSuspended(loadedSuspended);
      })
      .catch((e) => {
        const status = e instanceof ApiError ? e.status : 0;
        if (status === 401) {
          return router.replace({ pathname: '/login', params: { returnTo: '/admin' } });
        }
        if (status === 403) setReported(undefined);
        setError(
          status === 403
            ? '운영자만 볼 수 있어요.'
            : '신고를 불러오지 못했어요. 잠시 후 다시 열어주세요.',
        );
      });
  }, [router]);
  useFocusEffect(load);

  const release = (id: number) =>
    unsuspend(id)
      .then(load)
      .catch(() => setError('해제하지 못했어요. 잠시 후 다시 시도해 주세요.'));

  return (
    <SafeAreaView style={styles.screen} edges={['bottom']}>
      <ScrollView contentContainerStyle={styles.content}>
        <Text style={styles.greeting}>들어온 신고</Text>
        {error !== '' && (
          <Text accessibilityRole="alert" style={styles.sub}>
            {error}
          </Text>
        )}
        {reported?.length === 0 && <Text style={styles.sub}>처리할 신고가 없어요.</Text>}
        {reported?.map((item) => (
          <ReportedCard
            key={`${item.targetType}-${item.targetId}`}
            reported={item}
            onResolved={load}
          />
        ))}
        {reported && suspended.length > 0 && (
          <>
            <Text style={styles.title}>정지한 회원</Text>
            {suspended.map((member) => (
              <View key={member.id} style={styles.member}>
                <Text style={styles.nickname}>{member.nickname}</Text>
                <Pressable
                  accessibilityRole="button"
                  accessibilityLabel={`${member.nickname} 정지 해제`}
                  onPress={() => release(member.id)}
                  style={styles.action}>
                  <Text style={styles.actionText}>해제</Text>
                </Pressable>
              </View>
            ))}
          </>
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
    gap: 12,
  },
  greeting: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.greeting },
  title: {
    color: colors.text,
    fontFamily: font.medium,
    fontSize: fontSize.large,
    paddingTop: 12,
  },
  sub: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.body },
  member: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingLeft: 18,
    paddingRight: 8,
    paddingVertical: 6,
    borderRadius: radius,
    backgroundColor: colors.card,
  },
  nickname: { flex: 1, color: colors.text, fontFamily: font.medium, fontSize: fontSize.body },
  action: { minWidth: 56, minHeight: 48, alignItems: 'center', justifyContent: 'center' },
  actionText: { color: colors.accent, fontFamily: font.medium, fontSize: fontSize.small },
});
