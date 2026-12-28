import { useRouter } from 'expo-router';
import { Minus, Plus } from 'lucide-react-native';
import { useEffect, useState } from 'react';
import { Pressable, ScrollView, StyleSheet, Text, TextInput, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import { getMe, loginStep } from '@/api/auth';
import { saveError } from '@/api/client';
import { registerPush } from '@/api/push';
import { createRide, regions, type Kind, type Region } from '@/api/rides';
import { KindPicker } from '@/components/kind-picker';
import { OptionPicker } from '@/components/option-picker';
import { colors, font, fontSize, radius } from '@/theme';

const ccOptions = ['cc 무관', '125cc 이상', '300cc 이상'];
const paceOptions = ['천천히', '보통', '빠르게'];
const MIN_CAPACITY = 2;
const MAX_CAPACITY = 10;

// 숫자만 입력해도 19:30 형태로 만든다.
function formatTime(input: string) {
  const digits = input.replace(/\D/g, '').slice(0, 4);
  return digits.length > 2 ? `${digits.slice(0, 2)}:${digits.slice(2)}` : digits;
}

function isPast(time: string) {
  const now = new Date();
  const [hour, minute] = time.split(':').map(Number);
  return hour * 60 + minute <= now.getHours() * 60 + now.getMinutes();
}

export default function NewRideScreen() {
  const router = useRouter();
  const [kind, setKind] = useState<Kind>();
  const [destination, setDestination] = useState('');
  const [departureTime, setDepartureTime] = useState('');
  const [region, setRegion] = useState<Region>();
  const [meetingPoint, setMeetingPoint] = useState('');
  const [cc, setCc] = useState(ccOptions[0]);
  const [pace, setPace] = useState('보통');
  const [capacity, setCapacity] = useState(4);
  const [comment, setComment] = useState('');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  // 다 적고 나서 막히지 않도록 로그인과 프로필을 먼저 확인한다.
  useEffect(() => {
    getMe()
      .then((me) => {
        if (!me.nickname)
          router.replace({ pathname: '/profile', params: { returnTo: '/rides/new' } });
      })
      .catch((e) => {
        const step = loginStep(e, '/rides/new');
        if (step) router.replace(step);
      });
  }, [router]);

  const submit = async () => {
    if (!kind) return setError('어떤 벙인지 골라주세요.');
    if (!destination.trim()) return setError('목적지를 적어주세요.');
    if (!/^([01]\d|2[0-3]):[0-5]\d$/.test(departureTime))
      return setError('출발 시간을 19:30처럼 적어주세요.');
    if (isPast(departureTime)) return setError('이미 지난 시간이에요. 출발 시간을 바꿔주세요.');
    if (!region) return setError('집결지 지역을 골라주세요.');
    if (!meetingPoint.trim()) return setError('집결지를 적어주세요.');

    setError('');
    setSubmitting(true);
    try {
      const ride = await createRide({
        kind,
        destination: destination.trim(),
        departureTime,
        region,
        meetingPoint: meetingPoint.trim(),
        cc,
        pace,
        capacity,
        comment: comment.trim(),
      });
      registerPush(true);
      router.replace({ pathname: '/rides/[id]', params: { id: ride.id } });
    } catch (e) {
      const step = loginStep(e, '/rides/new');
      if (step) return router.replace(step);
      setError(saveError(e, '벙을 만들지 못했어요. 잠시 후 다시 시도해 주세요.'));
      setSubmitting(false);
    }
  };

  return (
    <SafeAreaView style={styles.screen} edges={['bottom']}>
      <ScrollView
        contentContainerStyle={styles.content}
        keyboardShouldPersistTaps="handled"
        automaticallyAdjustKeyboardInsets>
        <Text style={styles.greeting}>어떤 벙을 열어볼까요</Text>

        <KindPicker value={kind} onChange={setKind} />

        <View style={styles.field}>
          <Text style={styles.label}>목적지</Text>
          <TextInput
            accessibilityLabel="목적지"
            value={destination}
            onChangeText={setDestination}
            placeholder="예: 북악스카이웨이"
            placeholderTextColor={colors.textSub}
            maxLength={30}
            style={styles.input}
          />
        </View>

        <View style={styles.field}>
          <Text style={styles.label}>오늘 출발 시간</Text>
          <TextInput
            accessibilityLabel="오늘 출발 시간"
            value={departureTime}
            onChangeText={(text) => setDepartureTime(formatTime(text))}
            placeholder="예: 19:30"
            placeholderTextColor={colors.textSub}
            keyboardType="number-pad"
            style={styles.input}
          />
        </View>

        <View style={styles.field}>
          <Text style={styles.label}>집결지</Text>
          <OptionPicker options={regions} value={region} onChange={setRegion} />
          <TextInput
            accessibilityLabel="집결지"
            value={meetingPoint}
            onChangeText={setMeetingPoint}
            placeholder="예: 뚝섬한강공원 주차장"
            placeholderTextColor={colors.textSub}
            maxLength={30}
            style={styles.input}
          />
        </View>

        <View style={styles.field}>
          <Text style={styles.label}>배기량</Text>
          <OptionPicker options={ccOptions} value={cc} onChange={setCc} />
        </View>

        <View style={styles.field}>
          <Text style={styles.label}>페이스</Text>
          <OptionPicker options={paceOptions} value={pace} onChange={setPace} />
        </View>

        <View style={styles.field}>
          <Text style={styles.label}>나를 포함한 인원</Text>
          <View style={styles.stepper}>
            <Pressable
              accessibilityRole="button"
              accessibilityLabel="인원 줄이기"
              disabled={capacity <= MIN_CAPACITY}
              onPress={() => setCapacity(capacity - 1)}
              style={[styles.step, capacity <= MIN_CAPACITY && styles.stepDisabled]}>
              <Minus size={22} color={colors.accent} strokeWidth={1.5} />
            </Pressable>
            <Text style={styles.capacity}>{capacity}명</Text>
            <Pressable
              accessibilityRole="button"
              accessibilityLabel="인원 늘리기"
              disabled={capacity >= MAX_CAPACITY}
              onPress={() => setCapacity(capacity + 1)}
              style={[styles.step, capacity >= MAX_CAPACITY && styles.stepDisabled]}>
              <Plus size={22} color={colors.accent} strokeWidth={1.5} />
            </Pressable>
          </View>
        </View>

        <View style={styles.field}>
          <Text style={styles.label}>한마디 (선택)</Text>
          <TextInput
            accessibilityLabel="한마디"
            value={comment}
            onChangeText={setComment}
            placeholder="예: 야경만 보고 바로 해산합니다. 혼자 오셔도 편해요."
            placeholderTextColor={colors.textSub}
            maxLength={100}
            multiline
            style={[styles.input, styles.comment]}
          />
        </View>

        <View style={styles.field}>
          {error !== '' && (
            <Text accessibilityRole="alert" style={styles.error}>
              {error}
            </Text>
          )}
          <Pressable
            accessibilityRole="button"
            disabled={submitting}
            onPress={submit}
            style={({ pressed }) => [styles.button, (pressed || submitting) && styles.pressed]}>
            <Text style={styles.buttonText}>벙 만들기</Text>
          </Pressable>
        </View>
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
  comment: { minHeight: 96, textAlignVertical: 'top' },
  stepper: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    borderRadius: radius,
    backgroundColor: colors.card,
  },
  step: { width: 56, height: 56, alignItems: 'center', justifyContent: 'center' },
  stepDisabled: { opacity: 0.3 },
  capacity: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.body },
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
