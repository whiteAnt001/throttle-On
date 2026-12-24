import { useLocalSearchParams, useRouter } from 'expo-router';
import { useEffect, useState } from 'react';
import { ScrollView, StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import { loginStep } from '@/api/auth';
import { ApiError } from '@/api/client';
import { getReviewTargets, type ReviewTarget } from '@/api/reviews';
import { ReviewForm } from '@/components/review-form';
import { colors, font, fontSize } from '@/theme';

export default function ReviewScreen() {
  const router = useRouter();
  const { id } = useLocalSearchParams<{ id: string }>();
  const [targets, setTargets] = useState<ReviewTarget[]>();
  const [error, setError] = useState('');

  useEffect(() => {
    getReviewTargets(Number(id))
      .then(setTargets)
      .catch((e) => {
        const step = loginStep(e, `/rides/${id}/review`);
        if (step) return router.replace(step);
        const known = e instanceof ApiError && (e.status === 409 || e.status === 404);
        setError(known ? e.message : '불러오지 못했어요. 잠시 후 다시 열어주세요.');
      });
  }, [id, router]);

  return (
    <SafeAreaView style={styles.screen} edges={['bottom']}>
      <ScrollView
        contentContainerStyle={styles.content}
        keyboardShouldPersistTaps="handled"
        automaticallyAdjustKeyboardInsets>
        {targets && (
          <View style={styles.heading}>
            <Text style={styles.greeting}>같이 탄 분들은 어떠셨나요</Text>
            <Text style={styles.sub}>누가 남겼는지는 보이지 않아요. 별점은 고칠 수 없고, 한줄평은 지울 수 있어요.</Text>
          </View>
        )}
        {targets?.map((target) => (
          <ReviewForm key={target.memberId} rideId={Number(id)} target={target} />
        ))}
        {targets?.length === 0 && <Text style={styles.sub}>같이 탄 분이 없어요.</Text>}
        {error !== '' && <Text style={styles.sub}>{error}</Text>}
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
  greeting: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.greeting },
  sub: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.small },
});
