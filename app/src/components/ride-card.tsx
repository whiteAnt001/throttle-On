import { Link } from 'expo-router';
import { Pressable, StyleSheet, Text, View } from 'react-native';

import type { Ride } from '@/api/rides';
import { KindIcon } from '@/components/kind-icon';
import { colors, font, fontSize, radius } from '@/theme';

export function RideCard({ ride }: { ride: Ride }) {
  const isFull = ride.joined >= ride.capacity;
  const people = isFull ? '마감' : `${ride.joined}/${ride.capacity}명`;

  return (
    <Link href={{ pathname: '/rides/[id]', params: { id: ride.id } }} asChild>
      <Pressable style={styles.card}>
        <KindIcon kind={ride.kind} color={colors.accent} />
        <View style={styles.center}>
          <Text style={styles.destination}>{ride.destination}</Text>
          <Text style={styles.sub}>
            {ride.departureTime} {ride.meetingPoint ?? ride.region}
          </Text>
        </View>
        <Text style={styles.sub}>{ride.isCanceled ? '취소됨' : people}</Text>
      </Pressable>
    </Link>
  );
}

const styles = StyleSheet.create({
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
});
