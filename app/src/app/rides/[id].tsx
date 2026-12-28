import { useFocusEffect, useLocalSearchParams, useRouter } from 'expo-router';
import { ChevronRight } from 'lucide-react-native';
import { useCallback, useEffect, useState } from 'react';
import { Alert, Linking, Platform, Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import { getMe, loginStep } from '@/api/auth';
import { ApiError } from '@/api/client';
import type { Member } from '@/api/members';
import { registerPush } from '@/api/push';
import { getHostReviews, type ReviewSummary } from '@/api/reviews';
import { cancelRide, formatDate, getGuests, getRide, joinRide, leaveRide, type Ride } from '@/api/rides';
import { KindIcon } from '@/components/kind-icon';
import { MemberRow } from '@/components/member-row';
import { ReceivedReviews } from '@/components/received-reviews';
import { ReportLink } from '@/components/report-link';
import { colors, font, fontSize, radius } from '@/theme';

export default function RideDetailScreen() {
  const router = useRouter();
  const { id } = useLocalSearchParams<{ id: string }>();
  const [ride, setRide] = useState<Ride | null>();
  const [guests, setGuests] = useState<Member[]>([]);
  const [hostReviews, setHostReviews] = useState<ReviewSummary>();
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);
  const [confirming, setConfirming] = useState(false);
  const [myId, setMyId] = useState<number>();

  // 로그인하고 돌아왔을 때도 내 참여 상태가 맞도록 화면이 보일 때마다 불러온다.
  useFocusEffect(
    useCallback(() => {
      setError('');
      getRide(Number(id))
        .then(setRide)
        .catch(() => setError('벙을 불러오지 못했어요. 잠시 후 다시 열어주세요.'));
      // 평가를 못 불러와도 벙 정보는 볼 수 있어야 해서 오류를 따로 알리지 않는다.
      getHostReviews(Number(id))
        .then(setHostReviews)
        .catch(() => {});
    }, [id]),
  );

  // 벙을 연 사람에게만 취소 버튼을 보여준다. 로그인 전이면 없는 채로 둔다.
  const isJoined = ride?.isJoined;
  useEffect(() => {
    if (!isJoined) return;
    getMe()
      .then((me) => setMyId(me.id))
      .catch(() => {});
  }, [isJoined]);

  const rideId = ride?.id;
  const joined = ride?.joined;
  useFocusEffect(
    useCallback(() => {
      if (rideId === undefined) return;
      // 로그인하지 않았으면 참여자를 볼 수 없으니 인원수만 보여준다.
      getGuests(rideId)
        .then(setGuests)
        .catch(() => setGuests([]));
    }, [rideId, joined]),
  );

  if (!ride) {
    const message = ride === null ? '찾으시는 벙이 없어요.' : error;
    return message !== '' && <Text style={styles.notFound}>{message}</Text>;
  }

  const isFull = ride.joined >= ride.capacity;
  const isHost = ride.hostId === myId;
  const canLeave = ride.isJoined && !ride.isDeparted && !ride.isCanceled && myId !== undefined;
  const canReview = !ride.isCanceled && ride.isDeparted && ride.isJoined && ride.joined > 1;
  const disabled =
    !canReview && (ride.isCanceled || ride.isDeparted || ride.isJoined || isFull || saving);

  const buttonText = () => {
    if (ride.isCanceled) return '취소된 벙이에요';
    if (canReview) return '같이 탄 사람 평가하기';
    if (ride.isDeparted) return '이미 출발했어요';
    if (ride.isJoined) return '참여 중이에요';
    return isFull ? '마감됐어요' : '참여하기';
  };

  const openReview = () =>
    router.push({ pathname: '/rides/[id]/review', params: { id: ride.id } });

  const change = async (action: (id: number) => Promise<Ride>, failure: string) => {
    setError('');
    setSaving(true);
    try {
      setRide(await action(ride.id));
    } catch (e) {
      const step = loginStep(e, `/rides/${ride.id}`);
      if (step) return router.push(step);
      // 409는 그사이 마감됐거나 출발했거나 취소된 경우라 서버 문구를 그대로 보여주고 최신 상태로 바꾼다.
      if (e instanceof ApiError && e.status === 409) {
        setError(e.message);
        getRide(ride.id).then(setRide).catch(() => {});
      } else {
        setError(failure);
      }
    } finally {
      setSaving(false);
      setConfirming(false);
    }
  };

  // 알림이 필요해지는 때라 참여한 다음에 권한을 묻는다.
  const joinAndRegister = async (rideId: number) => {
    const joinedRide = await joinRide(rideId);
    registerPush(true);
    return joinedRide;
  };
  const join = () =>
    change(joinAndRegister, '참여하지 못했어요. 잠시 후 다시 시도해 주세요.');
  const leave = () =>
    change(isHost ? cancelRide : leaveRide, '취소하지 못했어요. 잠시 후 다시 시도해 주세요.');

  const confirmText = () => {
    if (!isHost) return '이 벙에서 빠질까요?';
    const guestCount = ride.joined - 1;
    return guestCount > 0
      ? `참여한 ${guestCount}명도 탈 수 없게 돼요. 벙을 취소할까요?`
      : '벙을 취소할까요? 되돌릴 수 없어요.';
  };

  const needsJoinConfirm = ride.hasBlockedMember && !ride.isJoined && !disabled;
  // 참여한 줄 알고 지나치지 않도록 알림창으로 묻는다.
  const confirmJoin = () => {
    const title = '차단한 사람이 참여 중이에요';
    const message = '그래도 참여할까요?';
    // 웹에서는 Alert가 뜨지 않는다.
    if (Platform.OS === 'web') {
      if (window.confirm(`${title}.\n${message}`)) join();
      return;
    }
    Alert.alert(title, message, [
      { text: '돌아가기', style: 'cancel' },
      { text: '참여할게요', onPress: join },
    ]);
  };

  const pressMain = () => {
    if (canReview) return openReview();
    if (needsJoinConfirm) return confirmJoin();
    join();
  };

  // 집결지는 로그인한 사람에게만 보인다.
  const openMap = () => {
    if (ride.meetingPoint === null) {
      router.push({ pathname: '/login', params: { returnTo: `/rides/${ride.id}` } });
      return;
    }
    Linking.openURL(`https://map.kakao.com/link/search/${encodeURIComponent(ride.meetingPoint)}`);
  };

  return (
    <SafeAreaView style={styles.screen} edges={['bottom']}>
      <ScrollView contentContainerStyle={styles.content}>
        <View style={styles.heading}>
          <View style={styles.kind}>
            <KindIcon kind={ride.kind} color={colors.accent} />
            <Text style={styles.label}>{ride.kind}</Text>
          </View>
          <Text style={styles.destination}>{ride.destination}</Text>
          <Text style={styles.label}>{formatDate(ride.departureDate)} {ride.departureTime} 출발</Text>
        </View>

        <View style={styles.card}>
          {ride.comment !== '' && <Text style={styles.comment}>{ride.comment}</Text>}
          <MemberRow id={ride.hostId} nickname={ride.hostName} bike={ride.hostBike} />
          {hostReviews && <ReceivedReviews summary={hostReviews} />}
        </View>

        <Pressable
          accessibilityRole="link"
          onPress={openMap}
          style={({ pressed }) => [styles.card, styles.place, pressed && styles.pressed]}>
          <View style={styles.placeText}>
            <Text style={styles.label}>집결지</Text>
            <Text style={styles.value}>{ride.meetingPoint ?? ride.region}</Text>
          </View>
          <Text style={styles.mapLink}>
            {ride.meetingPoint === null ? '로그인하고 보기' : '지도 보기'}
          </Text>
          <ChevronRight size={18} color={colors.accent} strokeWidth={1.5} />
        </Pressable>

        <View style={[styles.card, styles.info]}>
          <View style={styles.infoRow}>
            <Text style={styles.label}>배기량</Text>
            <Text style={styles.value}>{ride.cc}</Text>
          </View>
          <View style={styles.infoRow}>
            <Text style={styles.label}>페이스</Text>
            <Text style={styles.value}>{ride.pace}</Text>
          </View>
          <View style={styles.infoRow}>
            <Text style={styles.label}>인원</Text>
            <Text style={styles.value}>
              {ride.joined}/{ride.capacity}명
            </Text>
          </View>
        </View>

        {ride.isChatOpen && (
          <Pressable
            accessibilityRole="link"
            onPress={() => router.push({ pathname: '/rides/[id]/chat', params: { id: ride.id } })}
            style={({ pressed }) => [styles.card, styles.place, pressed && styles.pressed]}>
            <Text style={[styles.value, styles.placeText]}>같이 타는 사람과 대화하기</Text>
            <ChevronRight size={18} color={colors.accent} strokeWidth={1.5} />
          </Pressable>
        )}

        {ride.hasBlockedMember && ride.isJoined && !ride.isDeparted && !ride.isCanceled && (
          <Text style={styles.error}>차단한 사람도 이 벙에 참여 중이에요.</Text>
        )}
        {guests.length > 0 && (
          <View style={styles.card}>
            <Text style={styles.label}>같이 타는 사람</Text>
            {guests.map(({ id, nickname, bike }) => (
              <MemberRow key={id} id={id} nickname={nickname} bike={bike} />
            ))}
          </View>
        )}
        {!isHost && <ReportLink targetType="RIDE" targetId={ride.id} label="이 벙 신고하기" />}
      </ScrollView>

      <View style={styles.footer}>
        {error !== '' && (
          <Text accessibilityRole="alert" style={styles.error}>
            {error}
          </Text>
        )}
        {confirming && canLeave ? (
          <>
            <Text style={styles.error}>{confirmText()}</Text>
            <View style={styles.choices}>
              <Pressable
                accessibilityRole="button"
                disabled={saving}
                onPress={() => setConfirming(false)}
                style={[styles.button, styles.choice, styles.buttonDisabled]}>
                <Text style={[styles.buttonText, styles.buttonTextDisabled]}>돌아가기</Text>
              </Pressable>
              <Pressable
                accessibilityRole="button"
                disabled={saving}
                onPress={leave}
                style={({ pressed }) => [
                  styles.button,
                  styles.choice,
                  (pressed || saving) && styles.pressed,
                ]}>
                <Text style={styles.buttonText}>취소할게요</Text>
              </Pressable>
            </View>
          </>
        ) : (
          <>
            <Pressable
              accessibilityRole="button"
              disabled={disabled}
              onPress={pressMain}
              style={({ pressed }) => [
                styles.button,
                disabled && styles.buttonDisabled,
                pressed && styles.pressed,
              ]}>
              <Text style={[styles.buttonText, disabled && styles.buttonTextDisabled]}>
                {buttonText()}
              </Text>
            </Pressable>
            {canLeave && (
              <Pressable
                accessibilityRole="button"
                onPress={() => setConfirming(true)}
                style={styles.leave}>
                <Text style={styles.leaveText}>{isHost ? '벙 취소하기' : '참여 취소하기'}</Text>
              </Pressable>
            )}
          </>
        )}
      </View>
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
    paddingBottom: 24,
    gap: 12,
  },
  heading: { gap: 8, paddingTop: 8, paddingBottom: 12 },
  kind: { flexDirection: 'row', alignItems: 'center', gap: 8 },
  destination: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.greeting },
  card: { padding: 20, borderRadius: radius, backgroundColor: colors.card, gap: 10 },
  comment: {
    color: colors.text,
    fontFamily: font.regular,
    fontSize: fontSize.body,
    lineHeight: 25,
  },
  place: { flexDirection: 'row', alignItems: 'center', gap: 4 },
  placeText: { flex: 1, gap: 6 },
  mapLink: { color: colors.accent, fontFamily: font.medium, fontSize: fontSize.small },
  info: { gap: 16 },
  infoRow: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  label: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.small },
  value: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.body },
  footer: {
    width: '100%',
    maxWidth: 600,
    alignSelf: 'center',
    paddingHorizontal: 20,
    paddingVertical: 12,
    gap: 10,
  },
  error: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.body },
  button: {
    minHeight: 56,
    borderRadius: radius,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: colors.accent,
  },
  choices: { flexDirection: 'row', gap: 10 },
  choice: { flex: 1 },
  leave: { minHeight: 48, alignItems: 'center', justifyContent: 'center' },
  leaveText: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.body },
  buttonDisabled: { backgroundColor: colors.card },
  buttonText: { color: colors.onAccent, fontFamily: font.medium, fontSize: fontSize.body },
  buttonTextDisabled: { color: colors.textSub },
  pressed: { opacity: 0.6 },
  notFound: {
    color: colors.textSub,
    fontFamily: font.regular,
    fontSize: fontSize.body,
    padding: 20,
  },
});
