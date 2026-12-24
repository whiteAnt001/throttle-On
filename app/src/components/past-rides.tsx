import { Link, useFocusEffect } from 'expo-router';
import { useCallback, useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';

import { getPastRides, type PastRide } from '@/api/reviews';
import { formatDate } from '@/api/rides';
import { KindIcon } from '@/components/kind-icon';
import { colors, font, fontSize, radius } from '@/theme';

export function PastRides() {
  const [rides, setRides] = useState<PastRide[]>();
  const [failed, setFailed] = useState(false);

  useFocusEffect(
    useCallback(() => {
      setFailed(false);
      getPastRides()
        .then(setRides)
        .catch(() => setFailed(true));
    }, []),
  );

  return (
    <View style={styles.list}>
      <Text style={styles.title}>다녀온 벙</Text>
      {failed && <Text style={styles.sub}>다녀온 벙을 불러오지 못했어요.</Text>}
      {rides?.length === 0 && <Text style={styles.sub}>아직 다녀온 벙이 없어요.</Text>}
      {rides?.map((ride) => (
        <Link
          key={ride.id}
          href={{
            pathname: ride.canReview && !ride.isChatOpen ? '/rides/[id]/review' : '/rides/[id]',
            params: { id: ride.id },
          }}
          asChild>
          <Pressable style={styles.card}>
            <KindIcon kind={ride.kind} color={colors.accent} />
            <View style={styles.center}>
              <Text style={styles.destination}>{ride.destination}</Text>
              <Text style={styles.sub}>{formatDate(ride.departureDate)}</Text>
            </View>
            {(ride.isChatOpen || ride.canReview) && (
              <Text style={styles.action}>{ride.isChatOpen ? '대화와 평가' : '평가하기'}</Text>
            )}
          </Pressable>
        </Link>
      ))}
    </View>
  );
}

const styles = StyleSheet.create({
  list: { gap: 12 },
  title: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.large },
  card: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 16,
    paddingHorizontal: 18,
    paddingVertical: 20,
    borderRadius: radius,
    backgroundColor: colors.card,
  },
  center: { flex: 1, gap: 6 },
  destination: { color: colors.text, fontFamily: font.medium, fontSize: fontSize.large },
  sub: { color: colors.textSub, fontFamily: font.regular, fontSize: fontSize.small },
  action: { color: colors.accent, fontFamily: font.medium, fontSize: fontSize.small },
});
