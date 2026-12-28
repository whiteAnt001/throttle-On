import { Link, useFocusEffect, useRouter } from 'expo-router';
import { useCallback, useState } from 'react';
import { Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import { loginStep, safePath } from '@/api/auth';
import { getNotifications, readNotifications, type Notification } from '@/api/notifications';
import { formatDate } from '@/api/rides';
import { colors, font, fontSize, radius } from '@/theme';

export default function NotificationsScreen() {
  const router = useRouter();
  const [notifications, setNotifications] = useState<Notification[]>();
  const [failed, setFailed] = useState(false);

  const load = useCallback(() => {
    setFailed(false);
    getNotifications()
      .then((loaded) => {
        setNotifications(loaded);
        // 새로 온 것이 무엇인지 알 수 있도록 지금 화면의 점은 그대로 둔다.
        if (loaded.some(({ isRead }) => !isRead)) readNotifications(loaded[0].id).catch(() => {});
      })
      .catch((e) => {
        const step = loginStep(e, '/notifications');
        if (step) router.replace(step);
        else setFailed(true);
      });
  }, [router]);

  useFocusEffect(load);

  return (
    <SafeAreaView style={styles.screen} edges={['bottom']}>
      <ScrollView contentContainerStyle={styles.content}>
        <Text style={styles.greeting}>알림</Text>
        {notifications?.map(({ id, title, text, path, sentDate, sentTime, isRead }) => (
          <Link key={id} href={safePath(path)} asChild>
            <Pressable style={styles.card}>
              <View style={styles.heading}>
                <Text style={styles.title}>{title}</Text>
                {!isRead && <View accessibilityLabel="새 알림" style={styles.dot} />}
              </View>
              <Text style={styles.text}>{text}</Text>
              <Text style={styles.sub}>
                {formatDate(sentDate)} {sentTime}
              </Text>
            </Pressable>
          </Link>
        ))}
        {notifications?.length === 0 && <Text style={styles.sub}>아직 온 알림이 없어요.</Text>}
        {failed && (
          <Pressable accessibilityRole="button" onPress={load} style={styles.retry}>
            <Text style={styles.text}>알림을 불러오지 못했어요.</Text>
            <Text style={styles.retryText}>다시 시도</Text>
          </Pressable>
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
  greeting: {
    color: colors.text,
    fontFamily: font.medium,
    fontSize: fontSize.greeting,
    paddingBottom: 8,
  },
  card: { padding: 20, borderRadius: radius, backgroundColor: colors.card, gap: 6 },
  heading: { flexDirection: 'row', alignItems: 'center', gap: 8 },
  title: { flexShrink: 1, color: colors.text, fontFamily: font.medium, fontSize: fontSize.large },
  dot: { width: 8, height: 8, borderRadius: 4, backgroundColor: colors.accent },
  text: { color: colors.text, fontFamily: font.regular, fontSize: fontSize.body },
  sub: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.small },
  retry: { minHeight: 48, flexDirection: 'row', alignItems: 'center', gap: 12 },
  retryText: { color: colors.accent, fontFamily: font.medium, fontSize: fontSize.body },
});
