import { useFocusEffect, useLocalSearchParams, useRouter } from 'expo-router';
import { useCallback, useState } from 'react';
import { ScrollView, StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import { getMe, loginStep } from '@/api/auth';
import { ApiError } from '@/api/client';
import { getBlocks, getMember, type Member } from '@/api/members';
import { getMemberReviews, type ReviewSummary } from '@/api/reviews';
import { BlockButton } from '@/components/block-button';
import { ReceivedReviews } from '@/components/received-reviews';
import { ReportLink } from '@/components/report-link';
import { colors, font, fontSize, radius } from '@/theme';

export default function MemberScreen() {
  const router = useRouter();
  const { id } = useLocalSearchParams<{ id: string }>();
  const [member, setMember] = useState<Member>();
  const [reviews, setReviews] = useState<ReviewSummary>();
  const [isMe, setIsMe] = useState(true);
  const [isBlocked, setIsBlocked] = useState(false);
  const [error, setError] = useState('');

  useFocusEffect(
    useCallback(() => {
      setError('');
      Promise.all([getMember(Number(id)), getMemberReviews(Number(id)), getMe(), getBlocks()])
        .then(([loadedMember, loadedReviews, me, blocks]) => {
          setMember(loadedMember);
          setReviews(loadedReviews);
          setIsMe(me.id === loadedMember.id);
          setIsBlocked(blocks.some((blocked) => blocked.id === loadedMember.id));
        })
        .catch((e) => {
          const step = loginStep(e, `/members/${id}`);
          if (step) return router.replace(step);
          const notFound = e instanceof ApiError && e.status === 404;
          setError(
            notFound ? e.message : '프로필을 불러오지 못했어요. 잠시 후 다시 열어주세요.',
          );
        });
    }, [id, router]),
  );

  return (
    <SafeAreaView style={styles.screen} edges={['bottom']}>
      <ScrollView contentContainerStyle={styles.content}>
        {error !== '' && <Text style={styles.sub}>{error}</Text>}
        {member && (
          <View style={styles.heading}>
            <Text style={styles.nickname}>{member.nickname}</Text>
            <Text style={styles.sub}>{member.bike}</Text>
            {member.intro !== '' && <Text style={styles.intro}>{member.intro}</Text>}
          </View>
        )}
        {reviews && (
          <View style={styles.card}>
            <ReceivedReviews summary={reviews} />
          </View>
        )}
        {member && !isMe && (
          <View>
            <BlockButton memberId={member.id} isBlocked={isBlocked} onChange={setIsBlocked} />
            <ReportLink targetType="MEMBER" targetId={member.id} label="이 회원 신고하기" />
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
    gap: 12,
  },
  heading: { gap: 8, paddingBottom: 8 },
  nickname: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.greeting },
  sub: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.body },
  intro: {
    color: colors.text,
    fontFamily: font.regular,
    fontSize: fontSize.body,
    lineHeight: 25,
    paddingTop: 4,
  },
  card: { padding: 20, borderRadius: radius, backgroundColor: colors.card },
});
