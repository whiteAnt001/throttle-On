import { useLocalSearchParams, useRouter } from 'expo-router';
import { useEffect, useState } from 'react';
import { Pressable, ScrollView, StyleSheet, Text, TextInput, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import { getMe, loginStep } from '@/api/auth';
import { ApiError } from '@/api/client';
import { createReport, reasons, type Reason, type ReportTarget } from '@/api/reports';
import { colors, font, fontSize, radius } from '@/theme';

export default function ReportScreen() {
  const router = useRouter();
  const { targetType, targetId } = useLocalSearchParams<{
    targetType: ReportTarget;
    targetId: string;
  }>();
  const [reason, setReason] = useState<Reason>();
  const [detail, setDetail] = useState('');
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);
  const [done, setDone] = useState(false);
  const returnTo = `/report?targetType=${targetType}&targetId=${targetId}`;

  // 다 적고 나서 막히지 않도록 로그인을 먼저 확인한다.
  useEffect(() => {
    getMe().catch((e) => {
      const step = loginStep(e, returnTo);
      if (step) router.replace(step);
    });
  }, [returnTo, router]);

  const submit = async () => {
    if (!reason) return setError('신고하는 이유를 골라주세요.');

    setError('');
    setSaving(true);
    try {
      await createReport({ targetType, targetId: Number(targetId), reason, detail: detail.trim() });
      setDone(true);
    } catch (e) {
      const step = loginStep(e, returnTo);
      if (step) return router.replace(step);
      const known = e instanceof ApiError && (e.status === 409 || e.status === 404);
      setError(known ? e.message : '신고하지 못했어요. 잠시 후 다시 시도해 주세요.');
      setSaving(false);
    }
  };

  if (done) {
    return (
      <SafeAreaView style={styles.screen} edges={['bottom']}>
        <View style={styles.content}>
          <Text style={styles.greeting}>신고를 받았어요</Text>
          <Text style={styles.sub}>누가 신고했는지는 상대에게 알리지 않아요.</Text>
          <Pressable
            accessibilityRole="button"
            onPress={() => (router.canGoBack() ? router.back() : router.replace('/'))}
            style={({ pressed }) => [styles.button, pressed && styles.pressed]}>
            <Text style={styles.buttonText}>돌아가기</Text>
          </Pressable>
        </View>
      </SafeAreaView>
    );
  }

  return (
    <SafeAreaView style={styles.screen} edges={['bottom']}>
      <ScrollView
        contentContainerStyle={styles.content}
        keyboardShouldPersistTaps="handled"
        automaticallyAdjustKeyboardInsets>
        <Text style={styles.greeting}>신고하는 이유를 알려주세요</Text>
        <View style={styles.reasons}>
          {reasons.map((item) => {
            const selected = item === reason;
            return (
              <Pressable
                key={item}
                accessibilityRole="button"
                aria-selected={selected}
                onPress={() => setReason(item)}
                style={[styles.reason, selected && styles.selected]}>
                <Text style={[styles.reasonText, selected && styles.selectedText]}>{item}</Text>
              </Pressable>
            );
          })}
        </View>
        <TextInput
          accessibilityLabel="자세한 내용"
          value={detail}
          onChangeText={setDetail}
          placeholder="자세한 내용 (선택)"
          placeholderTextColor={colors.textSub}
          maxLength={200}
          multiline
          style={styles.input}
        />
        {error !== '' && (
          <Text accessibilityRole="alert" style={styles.error}>
            {error}
          </Text>
        )}
        <Pressable
          accessibilityRole="button"
          disabled={saving}
          onPress={submit}
          style={({ pressed }) => [styles.button, (pressed || saving) && styles.pressed]}>
          <Text style={styles.buttonText}>신고하기</Text>
        </Pressable>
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
    gap: 16,
  },
  greeting: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.greeting },
  sub: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.body },
  reasons: { gap: 8 },
  reason: {
    minHeight: 52,
    justifyContent: 'center',
    paddingHorizontal: 18,
    borderRadius: 16,
    backgroundColor: colors.card,
  },
  selected: { backgroundColor: colors.accent },
  reasonText: { color: colors.text, fontFamily: font.regular, fontSize: fontSize.body },
  selectedText: { color: colors.onAccent },
  input: {
    minHeight: 96,
    paddingHorizontal: 18,
    paddingVertical: 16,
    borderRadius: radius,
    backgroundColor: colors.card,
    color: colors.text,
    fontFamily: font.regular,
    fontSize: fontSize.body,
    textAlignVertical: 'top',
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
  pressed: { opacity: 0.6 },
});
