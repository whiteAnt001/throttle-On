import { useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';

import { blockMember, unblockMember } from '@/api/members';
import { colors, font, fontSize, radius } from '@/theme';

type Props = { memberId: number; isBlocked: boolean; onChange: (isBlocked: boolean) => void };

export function BlockButton({ memberId, isBlocked, onChange }: Props) {
  const [confirming, setConfirming] = useState(false);
  const [failed, setFailed] = useState(false);

  const change = () => {
    setFailed(false);
    (isBlocked ? unblockMember(memberId) : blockMember(memberId))
      .then(() => {
        setConfirming(false);
        onChange(!isBlocked);
      })
      .catch(() => setFailed(true));
  };

  return (
    <View>
      {confirming ? (
        <View style={styles.card}>
          <Text style={styles.title}>이 회원을 차단할까요?</Text>
          <Text style={styles.sub}>
            서로 만든 벙이 보이지 않고, 내가 참여한 벙에 들어올 수 없어요. 이미 같이 참여한 벙은
            그대로예요. 상대에게는 알리지 않아요.
          </Text>
          <View style={styles.choices}>
            <Pressable
              accessibilityRole="button"
              onPress={() => setConfirming(false)}
              style={[styles.choice, styles.back]}>
              <Text style={styles.backText}>돌아가기</Text>
            </Pressable>
            <Pressable accessibilityRole="button" onPress={change} style={styles.choice}>
              <Text style={styles.confirmText}>차단할게요</Text>
            </Pressable>
          </View>
        </View>
      ) : (
        <Pressable
          accessibilityRole="button"
          onPress={isBlocked ? change : () => setConfirming(true)}
          style={styles.link}>
          <Text style={styles.sub}>{isBlocked ? '차단 해제하기' : '이 회원 차단하기'}</Text>
        </Pressable>
      )}
      {failed && (
        <Text accessibilityRole="alert" style={styles.sub}>
          처리하지 못했어요. 잠시 후 다시 시도해 주세요.
        </Text>
      )}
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
  link: { minHeight: 48, alignItems: 'center', justifyContent: 'center' },
});
