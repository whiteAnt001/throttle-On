import { useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';

import { withdraw } from '@/api/auth';
import { colors, font, fontSize, radius } from '@/theme';

export function WithdrawButton({ onDone }: { onDone: () => void }) {
  const [confirming, setConfirming] = useState(false);
  const [saving, setSaving] = useState(false);
  const [failed, setFailed] = useState(false);

  const submit = () => {
    setFailed(false);
    setSaving(true);
    withdraw()
      .then(onDone)
      .catch(() => {
        setFailed(true);
        setSaving(false);
      });
  };

  if (!confirming) {
    return (
      <Pressable
        accessibilityRole="button"
        onPress={() => setConfirming(true)}
        style={styles.link}>
        <Text style={styles.sub}>회원 탈퇴</Text>
      </Pressable>
    );
  }

  return (
    <View style={styles.card}>
      <Text style={styles.title}>정말 탈퇴할까요?</Text>
      <Text style={styles.sub}>
        프로필이 지워지고 되돌릴 수 없어요. 내가 연 출발 전 벙은 취소되고, 참여한 벙에서도 빠져요.
        남긴 평가는 이름 없이 남으니, 지우고 싶은 한줄평은 먼저 지워주세요.
      </Text>
      {failed && (
        <Text accessibilityRole="alert" style={styles.title}>
          탈퇴하지 못했어요. 잠시 후 다시 시도해 주세요.
        </Text>
      )}
      <View style={styles.choices}>
        <Pressable
          accessibilityRole="button"
          disabled={saving}
          onPress={() => setConfirming(false)}
          style={[styles.choice, styles.back]}>
          <Text style={styles.backText}>돌아가기</Text>
        </Pressable>
        <Pressable
          accessibilityRole="button"
          disabled={saving}
          onPress={submit}
          style={[styles.choice, saving && styles.pressed]}>
          <Text style={styles.confirmText}>탈퇴할게요</Text>
        </Pressable>
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  card: { padding: 20, borderRadius: radius, backgroundColor: colors.card, gap: 10 },
  title: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.body },
  sub: {
    color: colors.textSub,
    fontFamily: font.regular,
    fontSize: fontSize.small,
    lineHeight: 21,
  },
  choices: { flexDirection: 'row', gap: 10, paddingTop: 6 },
  choice: {
    flex: 1,
    minHeight: 52,
    alignItems: 'center',
    justifyContent: 'center',
    borderRadius: 16,
    backgroundColor: colors.accent,
  },
  back: { backgroundColor: colors.background },
  backText: { color: colors.textSub, fontFamily: font.medium, fontSize: fontSize.body },
  confirmText: { color: colors.onAccent, fontFamily: font.medium, fontSize: fontSize.body },
  pressed: { opacity: 0.6 },
  link: { minHeight: 48, alignItems: 'center', justifyContent: 'center' },
});
