import { useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';

import { resolveReport, type AdminAction, type Reported } from '@/api/admin';
import { ApiError } from '@/api/client';
import { colors, font, fontSize, radius } from '@/theme';

const targetLabels = { REVIEW: '한줄평', MEMBER: '회원', RIDE: '벙', MESSAGE: '메시지' };

type Props = { reported: Reported; onResolved: () => void };

export function ReportedCard({ reported, onResolved }: Props) {
  const [action, setAction] = useState<AdminAction>();
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  const isRide = reported.targetType === 'RIDE';
  const choices: { action: AdminAction; label: string; confirm: string }[] = [
    { action: 'DISMISS', label: '문제없음', confirm: '신고를 닫을까요? 숨겨졌다면 다시 보여요.' },
  ];
  if (reported.canTakeDown) {
    choices.push({
      action: 'TAKE_DOWN',
      label: isRide ? '벙 취소' : '숨기기',
      confirm: isRide
        ? '이 벙을 취소할까요? 되돌릴 수 없어요.'
        : reported.targetType === 'MESSAGE'
          ? '메시지를 숨길까요?'
          : '한줄평을 숨길까요? 별점은 남아요.',
    });
  }
  if (!reported.isOwnerSuspended) {
    choices.push({
      action: 'SUSPEND',
      label: '회원 정지',
      confirm: `${reported.ownerNickname ?? '이 회원'}님을 정지할까요? 연 벙은 취소되고 참여한 벙에서도 빠져요.`,
    });
  }
  const chosen = choices.find((choice) => choice.action === action);

  const resolve = () => {
    if (!action) return;
    setError('');
    setSaving(true);
    resolveReport(reported, action)
      .then(onResolved)
      .catch((e) => {
        setError((e instanceof ApiError && e.message) || '처리하지 못했어요. 다시 시도해 주세요.');
        setSaving(false);
      });
  };

  return (
    <View style={styles.card}>
      <Text style={styles.sub}>
        {targetLabels[reported.targetType]} 신고 {reported.reasons.length}건
      </Text>
      <Text style={styles.content}>{reported.content || '쓴 사람이 지운 한줄평이에요.'}</Text>
      <Text style={styles.sub}>
        {isRide ? '연 사람' : reported.targetType === 'MEMBER' ? '회원' : '쓴 사람'}{' '}
        {reported.ownerNickname}
        {reported.isOwnerSuspended && ' (정지됨)'}
      </Text>
      <View style={styles.reasons}>
        {reported.reasons.map(({ reason, detail }, i) => (
          <Text key={i} style={styles.reason}>
            {detail ? `${reason}: ${detail}` : reason}
          </Text>
        ))}
      </View>
      {chosen && <Text style={styles.confirm}>{chosen.confirm}</Text>}
      {error !== '' && (
        <Text accessibilityRole="alert" style={styles.confirm}>
          {error}
        </Text>
      )}
      <View style={styles.buttons}>
        {chosen ? (
          <>
            <Pressable
              accessibilityRole="button"
              disabled={saving}
              onPress={() => {
                setAction(undefined);
                setError('');
              }}
              style={styles.button}>
              <Text style={styles.buttonText}>돌아가기</Text>
            </Pressable>
            <Pressable
              accessibilityRole="button"
              disabled={saving}
              onPress={resolve}
              style={[styles.button, styles.primary, saving && styles.pressed]}>
              <Text style={styles.primaryText}>네, 할게요</Text>
            </Pressable>
          </>
        ) : (
          choices.map((choice) => (
            <Pressable
              key={choice.action}
              accessibilityRole="button"
              onPress={() => setAction(choice.action)}
              style={styles.button}>
              <Text style={styles.buttonText}>{choice.label}</Text>
            </Pressable>
          ))
        )}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  card: { padding: 20, borderRadius: radius, backgroundColor: colors.card, gap: 10 },
  sub: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.small },
  content: {
    color: colors.text,
    fontFamily: font.medium,
    fontSize: fontSize.body,
    lineHeight: 24,
  },
  reasons: { gap: 4 },
  reason: { color: colors.text, fontFamily: font.regular, fontSize: fontSize.small },
  confirm: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.small },
  buttons: { flexDirection: 'row', gap: 8, paddingTop: 6 },
  button: {
    flex: 1,
    minHeight: 48,
    alignItems: 'center',
    justifyContent: 'center',
    borderRadius: 16,
    backgroundColor: colors.background,
  },
  buttonText: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.small },
  primary: { backgroundColor: colors.accent },
  primaryText: { color: colors.onAccent, fontFamily: font.medium, fontSize: fontSize.small },
  pressed: { opacity: 0.6 },
});
